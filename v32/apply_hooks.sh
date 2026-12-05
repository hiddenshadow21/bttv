#!/bin/bash
# Apply BTTV hooks to verified Twitch 32.2.0 entry points.
set -euo pipefail
cd /usr/build/work
# Reset source changes before each patch pass; preserve untracked build outputs.
git checkout -q base -- .
python3 /repo/v32/apply_hooks_32_2.py --work /usr/build/work
# Patch Hermes bytecode after smali hooks, before apktool repackages the base.
# The source/target instruction sequences are checked by the patch script.
python3 /repo/v32/patch_hermes_timestamps.py \
  --bundle /usr/build/work/assets/index.android.bundle \
  --tool /usr/local/bin/hermes-decomp

git diff --stat
