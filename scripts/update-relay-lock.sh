#!/usr/bin/env bash
# Writes nix/relay-deps.json, the list of the files that Gradle downloads to build the relay, with their checksums.
# The nix package of the relay has only these files in its sandbox. Run it after an update of the version catalog.
set -euo pipefail
cd "$(dirname "$0")/.."

lock=nix/relay-deps.json
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT

# With an empty home, Gradle downloads each file that it needs, and it writes each address to its log.
gradle --gradle-user-home "$work/home" --no-daemon --no-build-cache --no-configuration-cache --configure-on-demand \
	--info :relay:installDist >"$work/log" || {
		tail --lines=40 "$work/log" >&2
		exit 1
	}
grep --only-matching --perl-regexp '^Downloading \Khttps://\S+' "$work/log" | sort --unique >"$work/addresses" || {
	echo "update-relay-lock: the log of Gradle has no download" >&2
	exit 1
}

# The cache of Gradle has each file as <group>/<artifact>/<version>/<SHA-1>/<file>. An address ends with the same parts,
# with a slash for each dot of the group. This needs no second download, because Maven Central limits them.
while read -r address; do
	directory=${address%/*} file=${address##*/}
	version=${directory##*/} directory=${directory%/*}
	artifact=${directory##*/} directory=${directory%/*}
	# The metadata of a library can give a file another name than the address has.
	for name in "$file" "*.${file##*.}"; do
		mapfile -t matches < <(find "$work/home/caches/modules-2/files-2.1"/*/"$artifact/$version" -type f -name "$name" |
			while read -r path; do
				group=${path#*/files-2.1/}
				group=${group%%/*}
				[[ $directory != */"${group//.//}" ]] || echo "$path"
			done)
		[ "${#matches[@]}" = 0 ] || break
	done
	[ "${#matches[@]}" = 1 ] || {
		echo "update-relay-lock: Gradle has ${#matches[@]} files of $address" >&2
		exit 1
	}
	echo "${matches[0]}"
done <"$work/addresses" >"$work/files"
xargs nix hash file <"$work/files" >"$work/checksums"
paste "$work/addresses" "$work/checksums" | jq --raw-input --null-input '[inputs / "\t" | {(.[0]): .[1]}] | add' >"$work/lock"
cp "$work/lock" "$lock"
echo "$lock has $(jq length "$lock") files. Build the package with: nix build .#relay"
