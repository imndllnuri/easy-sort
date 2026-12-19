#!/bin/bash
# Copies wiki/*.md and wiki/images into the GitHub wiki repo and pushes it.
set -e
root=$(cd "$(dirname "$0")/.." && pwd)
tmp=$(mktemp -d)
git clone git@github.com:imndllnuri/easy-sort.wiki.git "$tmp"
cp "$root"/wiki/*.md "$tmp"/
rm -f "$tmp/README.md"
mkdir -p "$tmp/images" && cp "$root"/wiki/images/* "$tmp/images/"
cd "$tmp" && git add -A && git commit -m "Update wiki" && git push
