{
  description = "A flake";

  inputs = {
    nixpkgs.url = "github:nixos/nixpkgs?ref=nixos-26.05";
    nixpkgs-unstable.url = "github:nixos/nixpkgs?ref=nixos-unstable";
    flake-utils.url = "github:numtide/flake-utils";
    unsareport.url = "github:UNSAReport/UNSAReport2?ref=dev";
  };

  outputs =
    {
      nixpkgs,
      nixpkgs-unstable,
      flake-utils,
      unsareport,
      ...
    }:
    flake-utils.lib.eachDefaultSystem (
      system:
      let
        pkgs = import nixpkgs {
          inherit system;
          config.allowUnfree = true;
        };
        unstable = import nixpkgs-unstable {
          inherit system;
          config.allowUnfree = true;
        };
        fonts = with pkgs; [ carlito ];
      in
      {
        devShells.default = pkgs.mkShell {
          packages = pkgs.lib.flatten [
            (with pkgs; [
              android-tools
              jdk21
              gradle
              bun
            ])
            (with unstable; [
              typst
              typstyle
              android-cli
              tinymist
            ])
            fonts
            unsareport.packages.${system}.default
          ];
          shellHook = ''
            unset SOURCE_DATE_EPOCH
            export ANDROID_HOME="''${ANDROID_HOME:-$HOME/Android/Sdk}"
            export ANDROID_SDK_ROOT="''${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
            export JAVA_HOME="''${JAVA_HOME:-${pkgs.jdk21.home}}"
            export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
          '';
          env = {
            TYPST_FONT_PATHS = pkgs.lib.concatMapStringsSep ":" (f: "${f}/share/fonts") fonts;
            JAVA_HOME = pkgs.jdk21.home;
          };
          buildInputs = [ pkgs.bashInteractive ];
        };
      }
    );
}
