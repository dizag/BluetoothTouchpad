# Functions for the scripts that put models and libraries in place. It is sourced, not run.

fail() {
    echo "$(basename "$0" .sh): $*" >&2
    exit 1
}

# matches_checksum <file> <SHA-256>
matches_checksum() {
    [[ "$(shasum -a 256 "$1" | cut -d ' ' -f 1)" == "$2" ]]
}

# is_in_place <target> <SHA-256>: says so when it is.
is_in_place() {
    [[ -f $1 ]] && matches_checksum "$1" "$2" && echo "$(basename "$1") is already there."
}

# fetch_file <target> <URL> <SHA-256>: downloads the file unless it is already there.
fetch_file() {
    local target=$1 url=$2 sha256=$3 name
    name=$(basename "$target")
    if is_in_place "$target" "$sha256"; then return; fi
    mkdir -p "$(dirname "$target")"
    part=$(mktemp "$target.XXXXXX")
    trap 'rm -f "$part"' EXIT
    curl --fail --location --output "$part" "$url"
    matches_checksum "$part" "$sha256" || fail "wrong SHA-256 of the downloaded $name; nothing was installed"
    mv "$part" "$target"
}
