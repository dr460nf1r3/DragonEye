#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# A Grafana that keeps its user, its service accounts, its annotations, its objects and the valid token in files. A new
# token is new each time.
mkdir -p "$work/bin" "$work/state" "$work/grafana"
echo "#!$BASH" >"$work/bin/curl"
cat >>"$work/bin/curl" <<'SH2'
cd "$GRAFANA_FILES" || exit 1
[ ! -e down ] || exit 7
method=GET token='' data=''
while (($# > 1)); do
	case $1 in
	--request) method=$2 && shift ;;
	--header) [[ $2 != @* ]] || token=$(sed 's/^Authorization: Bearer //' "${2#@}") ;&
	--data) data=$2 && shift ;;
	--user | --noproxy | --output) shift ;;
	esac
	shift
done
path=${1#http://127.0.0.1:3000}
echo "$method $path" >>calls
case "$method $path" in
"GET /api/user") [ "$token" = "$(cat token)" ] ;;
"GET /api/org/users/"*) if [ -e user ]; then echo '[{"login": "local2", "userId": 8}, {"login": "local", "userId": 7}]'; else echo '[]'; fi ;;
"POST /api/admin/users") touch user ;;
"PATCH /api/org/users/7") ;;
"GET /api/serviceaccounts/"*) jq --slurp '{serviceAccounts: map({id: .})}' accounts ;;
"DELETE /api/serviceaccounts/"*) sed --in-place "/^${path##*/}$/d" accounts ;;
"POST /api/serviceaccounts") wc -l <calls >>accounts && echo "{\"id\": $(tail -n 1 accounts)}" ;;
"POST /api/serviceaccounts/"*) echo "token of $(tail -n 1 accounts)" >token && jq --raw-input '{key: .}' token ;;
"GET /api/dashboards/uid/dragoneye-annotations") [ ! -e no-dashboard ] || exit 22 ;;
"GET /api/annotations?dashboardUID=dragoneye-annotations") jq --slurp . annotations ;;
"POST /api/annotations") echo 1 >>annotations ;;
"GET /apis/"*) [ -e "objects/${path##*/}" ] ;;
"POST /apis/"*) name=$(if [ "$data" = @- ]; then cat; else cat "${data#@}"; fi | jq --exit-status --raw-output .metadata.name) && mkdir -p objects && touch "objects/$name" ;;
*) exit 22 ;;
esac
SH2
chmod +x "$work/bin/curl"
printf '#!%s\n' "$BASH" >"$work/bin/sleep"
chmod +x "$work/bin/sleep"
touch "$work/grafana/accounts" "$work/grafana/annotations"
export PATH=$work/bin:$PATH GRAFANA_FILES=$work/grafana DRAGONEYE_STATE=$work/state DRAGONEYE_STACK_SRC=$scripts/../dev/stack
token=$DRAGONEYE_STATE/grafana-viewer-token

accounts() {
	rm -f "$GRAFANA_FILES/calls"
	bash -euo pipefail "$scripts/stack-accounts.sh"
}
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$GRAFANA_FILES/calls"; }
not_called() { ! called "$1"; }
has_valid_token() { diff "$token" "$GRAFANA_FILES/token"; }
has_annotations() { [ "$(wc -l <"$GRAFANA_FILES/annotations")" = 4 ]; }
has_shared_objects() { diff <(printf '%s\n' dragoneye-shared shared_folder--dragoneye shared_global) <(ls "$GRAFANA_FILES/objects"); }
made_no_object() { ! grep --quiet '^POST /apis/' "$GRAFANA_FILES/calls"; }
has_one_account() { [ "$(wc -l <"$GRAFANA_FILES/accounts")" = 1 ]; }

passes "stack-accounts: makes the accounts at the first start" accounts
passes "stack-accounts: makes the local user" called "POST /api/admin/users"
passes "stack-accounts: gives the role to the local user and not to a similar one" called "PATCH /api/org/users/7"
passes "stack-accounts: keeps the token" has_valid_token
passes "stack-accounts: only the owner can read the token" test "$(stat --format %a "$token")" = 600
passes "stack-accounts: makes the annotations" has_annotations

passes "stack-accounts: makes the shared variables and their dashboard" has_shared_objects

passes "stack-accounts: runs again on a restart" accounts
passes "stack-accounts: makes no second set of annotations" has_annotations
passes "stack-accounts: makes no shared variable again" made_no_object
passes "stack-accounts: makes no second user" not_called "POST /api/admin/users"
passes "stack-accounts: makes no second service account" not_called "POST /api/serviceaccounts"
passes "stack-accounts: has the same token" has_valid_token

echo other >"$GRAFANA_FILES/token"
passes "stack-accounts: replaces a token that Grafana refuses" accounts
passes "stack-accounts: has the new token" has_valid_token
passes "stack-accounts: removes the old service account" has_one_account
rm "$token"
passes "stack-accounts: replaces a lost token" accounts
passes "stack-accounts: has a token again" has_valid_token
passes "stack-accounts: still has one service account" has_one_account

touch "$GRAFANA_FILES/no-dashboard"
refuses "stack-accounts: does not wait for a missing dashboard without an end" "has no dashboard dragoneye-annotations" accounts
rm "$GRAFANA_FILES/no-dashboard"

touch "$GRAFANA_FILES/down"
if accounts >"$work/output" 2>&1; then failed "stack-accounts: fails without Grafana" "it passed"; fi
echo "ok    stack-accounts: fails without Grafana"
