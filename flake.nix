{
  description = "DragonEye: Android client for a Prometheus, Grafana and Alertmanager stack";

  inputs = {
    nixpkgs.url = "https://channels.nixos.org/nixos-unstable/nixexprs.tar.zst";
    # Keeps its own nixpkgs, because the nyx cache only has the packages built with that one.
    chaotic = {
      url = "github:chaotic-cx/nyx/nyxpkgs-unstable";
      inputs = {
        # Only the jscpd package is used, which needs neither of these.
        flake-schemas.follows = "";
        home-manager.follows = "";
      };
    };
    git-hooks = {
      url = "github:cachix/git-hooks.nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
    treefmt-nix = {
      url = "github:numtide/treefmt-nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
  };

  nixConfig = {
    extra-substituters = [ "https://nyx-cache.chaotic.cx/" ];
    extra-trusted-public-keys = [
      "nyx-cache.chaotic.cx:dJxTrgMC3V3cFfyIiBQDQorG6k1LsqurH/srpMSq7qk="
    ];
  };

  outputs =
    {
      self,
      nixpkgs,
      chaotic,
      treefmt-nix,
      git-hooks,
    }:
    let
      inherit (nixpkgs) lib;

      systems = [
        "x86_64-linux"
        "aarch64-linux"
        "aarch64-darwin"
      ];
      forAllSystems = f: lib.genAttrs systems (system: f (perSystem system));

      perSystem =
        system:
        let
          pkgs = import nixpkgs {
            inherit system;
            config = {
              allowUnfree = true;
              android_sdk.accept_license = true;
            };
          };

          treefmt = import ./nix/formatter.nix { inherit pkgs treefmt-nix; };
          android = import ./nix/android-sdk.nix { inherit pkgs; };
          androidWithoutEmulator = import ./nix/android-sdk.nix {
            inherit pkgs;
            includeEmulator = false;
          };
          wear = import ./nix/android-sdk.nix {
            inherit pkgs;
            systemImageType = "android-wear-signed";
          };
          # nixpkgs marks the web part of Authelia as broken on macOS.
          stack = lib.optionalAttrs pkgs.stdenv.hostPlatform.isLinux (
            import ./nix/stack.nix {
              inherit pkgs;
              src = ./dev/stack;
            }
          );
          emulator = import ./nix/emulator.nix { inherit pkgs android wear; };
          relay = import ./nix/relay.nix { inherit pkgs; };
          relayImage = import ./nix/relay-image.nix { inherit pkgs relay; };
          inherit (chaotic.legacyPackages.${system}) jscpd;
          secrets = import ./nix/secrets.nix { inherit pkgs; };
          duplication = import ./nix/duplication.nix { inherit pkgs jscpd; };
          preCommit = import ./nix/git-hooks.nix {
            inherit
              pkgs
              treefmt
              duplication
              secrets
              ;
            gitHooksLib = git-hooks.lib;
            src = ./.;
          };
          devshellWith =
            android: preCommitHook:
            import ./nix/devshell.nix {
              inherit
                pkgs
                android
                stack
                jscpd
                preCommitHook
                ;
              treefmtWrapper = treefmt.config.build.wrapper;
            };
        in
        {
          inherit
            pkgs
            treefmt
            stack
            relay
            relayImage
            emulator
            ;
          inherit (android) withEmulator;
          devshells = {
            default = devshellWith android preCommit.shellHook;
            # The jobs of the pipeline that need no emulator and make no commit.
            ci = devshellWith androidWithoutEmulator "";
            release = import ./nix/release-shell.nix {
              inherit pkgs;
              android = androidWithoutEmulator;
            };
          };
          checks = import ./nix/checks.nix {
            inherit
              pkgs
              self
              treefmt
              duplication
              secrets
              relay
              relayImage
              ;
            android = androidWithoutEmulator;
            src = ./.;
          };
        };
    in
    {
      formatter = forAllSystems ({ treefmt, ... }: treefmt.config.build.wrapper);

      devShells = forAllSystems ({ devshells, ... }: devshells);

      packages = forAllSystems (
        {
          pkgs,
          stack,
          relay,
          relayImage,
          ...
        }:
        stack
        // {
          inherit relay;
        }
        // lib.optionalAttrs pkgs.stdenv.hostPlatform.isLinux {
          relay-image = relayImage.images.${pkgs.go.GOARCH};
          relay-image-index = relayImage.index;
        }
      );

      nixosModules.relay =
        { pkgs, ... }:
        {
          imports = [ ./nix/relay-module.nix ];
          services.dragoneye-relay.package =
            lib.mkDefault
              self.packages.${pkgs.stdenv.hostPlatform.system}.relay;
        };

      apps = forAllSystems (
        {
          stack,
          emulator,
          withEmulator,
          ...
        }:
        lib.optionalAttrs withEmulator {
          emulator = {
            type = "app";
            program = lib.getExe emulator;
            meta.description = "Start Android in the emulator, or a watch with the argument wear";
          };
        }
        // lib.optionalAttrs (stack != { }) {
          stack = {
            type = "app";
            program = lib.getExe stack.stack;
            meta.description = "Start the local test stack";
          };
          stack-test = {
            type = "app";
            program = lib.getExe stack.stack-test;
            meta.description = "Start the test stack, run the smoke test and stop the stack";
          };
        }
      );

      checks = forAllSystems ({ checks, ... }: checks);
    };
}
