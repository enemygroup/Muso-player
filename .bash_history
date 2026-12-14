REPO=~/muso-player
ZIP=/storage/emulated/0/Download/muso-player-stage33-widget-pro.zip
SRC=~/muso-src
# 1. Zip extract karein
rm -rf "$SRC"
mkdir -p "$SRC"
unzip -q "$ZIP" -d "$SRC" || { echo "Zip extract nahi hua"; exit 1; }
# 2. Repo ko latest remote se sync karein (agar pehle se clone hai)
cd "$REPO" || { echo "Repo folder nahi mila: $REPO"; exit 1; }
REPO=~/muso-player
ZIP=/storage/emulated/0/Download/muso-player-stage33-widget-pro.zip
SRC=~/muso-src
# 1. Zip extract karein
rm -rf "$SRC"
mkdir -p "$SRC"
unzip -q "$ZIP" -d "$SRC" || { echo "Zip extract nahi hua"; exit 1; }
# 2. Repo ko latest remote se sync karein (agar pehle se clone hai)
cd "$REPO" || { echo "Repo folder nahi mila: $REPO"; exit 1; }
cd ~
rm -rf stage33
unzip -o /storage/Download/muso-player-stage33-widget-pro.zip
cp -r stage33/muso/. ~/
git add -A
git commit -m "Stage 33: Now Playing heart animation and actions"
git pull --rebase origin main
git push origin HEAD:main
clear
cd ~
rm -rf stage98
unzip -o /storage/Download/muso-player98-widgets.zip
cp -r stage98/muso/. ~/
git add -A
git commit -m "Stage 98: Now Playing heart animation and actions"
git pull --rebase origin main
git push origin HEAD:main
clear
REPO=~/muso-player
ZIP=/storage/emulated/0/Download/muso-player98-widgets.zip
SRC=~/muso-src
# 1. Zip extract karein
rm -rf "$SRC"
mkdir -p "$SRC"
unzip -q "$ZIP" -d "$SRC" || { echo "Zip extract nahi hua"; exit 1; }
# 2. Repo ko latest remote par sync karein
cd "$REPO" || { echo "Repo nahi mila: $REPO"; exit 1; }
