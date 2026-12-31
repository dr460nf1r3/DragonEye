# The block of a page that starts with a text, so a test that runs the block fails when the page has an error.
{ lib, page }:
start:
let
  blocks = lib.filter lib.isString (builtins.split "\n```[a-z]*\n" (builtins.readFile page));
  matches = lib.filter (lib.hasPrefix start) blocks;
in
assert lib.assertMsg (lib.length matches == 1) "${toString page} must have one block with ${start}";
lib.head matches
