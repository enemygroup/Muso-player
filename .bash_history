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
