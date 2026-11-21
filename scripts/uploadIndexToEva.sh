#!/usr/bin/env bash
set -euo pipefail

EVA_HOST="xpruzir00@eva.fit.vut.cz"
EVA_DIR="WWW/IIS"
PAGE_URL="http://www.stud.fit.vutbr.cz/~xpruzir00/IIS"

cd "../docs"

echo "==> Preparing $EVA_HOST:$EVA_DIR"
ssh "$EVA_HOST" "mkdir -p '$EVA_DIR'"

echo "==> Uploading index.html"
scp index.html "$EVA_HOST:$EVA_DIR/"
scp index.html "$EVA_HOST:WWW/"

echo "==> Setting permissions"
ssh "$EVA_HOST" "chmod o=x ~ && chmod -R o=rX,g= ~/WWW && chmod o+r ~/WWW/index.html ~/$EVA_DIR/index.html"

echo "==> Opening $PAGE_URL"
xdg-open "$PAGE_URL"

printf "\t(: SUCCESS :)\n"