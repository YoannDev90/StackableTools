#!/bin/bash

# 🔍 Script to automatically locate Minecraft launcher directories (Prism, Freesm, MultiMC, etc.)

echo "🔎 Searching for installed Minecraft launchers..."

# Common paths by OS (fallback if commands fail)
if [[ "$OSTYPE" == "linux-gnu"* ]]; then
    # Try Flatpak detection when available
    if command -v flatpak >/dev/null 2>&1; then
        echo "📦 Detecting via Flatpak..."
        FLATPAK_APPS=$(flatpak list --app --columns=application)

        # Prism
        if echo "$FLATPAK_APPS" | grep -q "org.prismlauncher.PrismLauncher"; then
            SEARCH_PATHS+=("$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher")
        fi
        # Freesm
        if echo "$FLATPAK_APPS" | grep -q -E "org.freesmTeam.freesmlauncher|io.github.freesm.FreesmLauncher"; then
            SEARCH_PATHS+=("$HOME/.var/app/org.freesmTeam.freesmlauncher/data/FreesmLauncher" "$HOME/.var/app/io.github.freesm.FreesmLauncher/data/FreesmLauncher")
        fi
        # Fjord
        if echo "$FLATPAK_APPS" | grep -q "org.unmojang.FjordLauncher"; then
            SEARCH_PATHS+=("$HOME/.var/app/org.unmojang.FjordLauncher/data/FjordLauncher")
        fi
    fi

    # Add standard paths
    SEARCH_PATHS+=(
        "$HOME/.local/share/PrismLauncher"
        "$HOME/.local/share/FreesmLauncher"
        "$HOME/.local/share/FjordLauncher"
        "$HOME/.local/share/MultiMC"
        "$HOME/.minecraft"
        "$HOME/.local/share/PolyMC"
    )
    INSTANCE_SUBDIR="instances"
elif [[ "$OSTYPE" == "darwin"* ]]; then
    # macOS - use 'mdfind' to find installed apps
    echo "🍎 Detecting macOS via mdfind..."
    MDFIND_PRISM=$(mdfind "kMDItemCFBundleIdentifier == 'org.prismlauncher.PrismLauncher'" | head -n 1)
    if [ -n "$MDFIND_PRISM" ]; then
        SEARCH_PATHS+=("$HOME/Library/Application Support/PrismLauncher")
    fi

    SEARCH_PATHS+=(
        "$HOME/Library/Application Support/PrismLauncher"
        "$HOME/Library/Application Support/FreesmLauncher"
        "$HOME/Library/Application Support/minecraft"
        "$HOME/Library/Application Support/MultiMC"
    )
    INSTANCE_SUBDIR="instances"
elif [[ "$OSTYPE" == "msys" ]] || [[ "$OSTYPE" == "cygwin" ]] || [[ "$OSTYPE" == "win32" ]]; then
    # Windows
    SEARCH_PATHS+=(
        "$APPDATA/PrismLauncher"
        "$APPDATA/FreesmLauncher"
        "$APPDATA/MultiMC"
        "$APPDATA/.minecraft"
    )
    INSTANCE_SUBDIR="instances"
fi

FOUND=false

echo "--- Results ---"
for path in "${SEARCH_PATHS[@]}"; do
    if [ -d "$path" ]; then
        echo "✅ FOUND: $path"

        # Special handling for the official launcher (versions/ instead of instances/)
        if [[ "$path" == *".minecraft"* ]]; then
             if [ -d "$path/versions" ]; then
                echo "   📂 Versions found in: $path/versions"
                ls -1 "$path/versions" | sed 's/^/      - /'
            fi
        # For Prism/MultiMC-style launchers
        elif [ -d "$path/$INSTANCE_SUBDIR" ]; then
            echo "   📂 Instances found in: $path/$INSTANCE_SUBDIR"
            ls -1 "$path/$INSTANCE_SUBDIR" | sed 's/^/      - /'
        fi
        FOUND=true
    fi
done

if [ "$FOUND" = false ]; then
    echo "❌ No standard launcher was found automatically."
    echo "💡 Check your installation or add your custom path to SEARCH_PATHS."
else
    echo "---"
    echo "💡 Copy one of these paths into your compile_config.json file (output_path field)."
fi
