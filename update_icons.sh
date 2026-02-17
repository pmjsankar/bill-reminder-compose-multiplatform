#!/bin/bash
set -e

# Source icon
icon_src="app_icon.png"

# Android directories
android_base="composeApp/src/androidMain/res"

# Function to resize and copy
resize_android() {
    size=$1
    folder=$2
    echo "Resizing to $size for $folder"
    convert "$icon_src" -resize "${size}x${size}" "$android_base/mipmap-$folder/ic_launcher.png"
    convert "$icon_src" -resize "${size}x${size}" "$android_base/mipmap-$folder/ic_launcher_round.png"
    # Note: Using square for round as placeholder, ideally should be masked but good enough for now.
}

# Android generations
resize_android 48 "mdpi"
resize_android 72 "hdpi"
resize_android 96 "xhdpi"
resize_android 144 "xxhdpi"
resize_android 192 "xxxhdpi"

# iOS
ios_base="iosApp/iosApp/Assets.xcassets/AppIcon.appiconset"
echo "Resizing for iOS AppIcon (1024x1024)"
convert "$icon_src" -resize "1024x1024" "$ios_base/AppIcon.png"

echo "Icon update complete."
