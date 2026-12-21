#!/usr/bin/env bash
# Publishes the Easy Sort jars (Fabric and NeoForge) as a Maven repository inside the easy-sort-api
# repository, so add-ons can use them with one line in their build file, no copying jars into libs/.
#
#   scripts/publish-api.sh [path-to-easy-sort-api-checkout]
#
# It builds, copies the result into <checkout>/maven, commits and pushes. Run it for each release.
set -euo pipefail
cd "$(dirname "$0")/.."
API_DIR="${1:-../easy-sort-api}"
REPO_URL="git@github.com:imndllnuri/easy-sort-api.git"

if [ ! -d "$API_DIR/.git" ]; then
	git clone "$REPO_URL" "$API_DIR"
fi
VERSION=$(grep '^mod_version=' gradle.properties | cut -d= -f2)

rm -rf build/api-maven
./gradlew :fabric:publishMavenJavaPublicationToApiRepoRepository :neoforge:publishMavenJavaPublicationToApiRepoRepository

mkdir -p "$API_DIR/maven"
cp -r build/api-maven/. "$API_DIR/maven/"
cd "$API_DIR"
git add -A
if git diff --cached --quiet; then
	echo "Nothing new to publish for $VERSION."
	exit 0
fi
git commit -q -m "Easy Sort $VERSION"
git push
echo "Published Easy Sort $VERSION to $REPO_URL"
