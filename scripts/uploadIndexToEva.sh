#!/usr/bin/env bash
set -euo pipefail

EVA_HOST="xpruzir00@eva.fit.vut.cz"
EVA_DIR="WWW/IIS"
PAGE_URL="http://www.stud.fit.vutbr.cz/~xpruzir00/IIS"

cd "../docs"

echo "==> Preparing $EVA_HOST:$EVA_DIR"
ssh "$EVA_HOST" "rm -rf '$EVA_DIR' && mkdir -p '$EVA_DIR'"

echo "==> Uploading index.html and images"
scp index.html usecase_diagram.png database_diagram.png "$EVA_HOST:$EVA_DIR/"

echo "==> Setting permissions"
ssh "$EVA_HOST" "chmod o=x ~ && chmod -R o=rX,g= ~/WWW"

echo "==> Opening $PAGE_URL"
xdg-open "$PAGE_URL"

echo "\t(: SUCCESS :)"