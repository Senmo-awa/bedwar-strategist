#!/usr/bin/env bash
set -euo pipefail

# 构建所有 Minecraft 版本，并把发布 jar 收集到 dist/。
# 需要 JDK 25 运行 Gradle/Loom；也可以通过 JAVA_HOME 指定。
VERSIONS=(1.21.8 1.21.9 1.21.10 1.21.11 26.1.2 26.2 26.3 26.4.1)
VERSION="${1:-1.0.0}"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
for v in "${VERSIONS[@]}"; do
    echo "===== Building Minecraft ${v} (mod ${VERSION}) ====="
    (
        cd "${ROOT}/versions/${v}"
        ./gradlew test build -Poverride_version="${VERSION}" --console=plain
    )
    jar="${ROOT}/versions/${v}/build/libs/${v}/bedwar-strategist-${VERSION}.jar"
    if [[ ! -f "${jar}" ]]; then
        jar="${ROOT}/versions/${v}/build/libs/bedwar-strategist-${VERSION}.jar"
    fi
    if [[ ! -f "${jar}" ]]; then
        echo "找不到构建产物：${ROOT}/versions/${v}/build/libs/${v}/bedwar-strategist-${VERSION}.jar" >&2
        exit 1
    fi
    mkdir -p "${ROOT}/dist"
    cp "${jar}" "${ROOT}/dist/bedwar-strategist-${VERSION}+mc${v}.jar"
done

(
    cd "${ROOT}/dist"
    sha256sum ./*.jar | sed 's/ \*/  /' > SHA256SUMS.txt
)
echo "完成：${ROOT}/dist"
