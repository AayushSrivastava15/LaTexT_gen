# Reverse Overleaf - Isolated XeLaTeX Compiler Sandbox
# Strictly sandboxed: non-root user, no network, no shell-escape, deterministic dependencies.

FROM debian:bookworm-slim

ENV DEBIAN_FRONTEND=noninteractive \
    LANG=C.UTF-8 \
    LC_ALL=C.UTF-8

# Install XeTeX, required fonts, and minimal build dependencies
RUN apt-get update && apt-get install -y --no-install-recommends \
    texlive-xetex \
    texlive-latex-recommended \
    texlive-latex-extra \
    texlive-fonts-recommended \
    ghostscript \
    fonts-dejavu-core \
    fonts-freefont-ttf \
    fonts-noto-core \
    fonts-noto-cjk \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Hardened security: disable shell-escape globally in TeX configuration
RUN echo "shell_escape = f" >> /etc/texmf/texmf.cnf

# Create non-root compiler sandbox user (UID 1001, GID 1001)
RUN groupadd -g 1001 latexgroup && \
    useradd -u 1001 -g latexgroup -m -d /home/latexuser -s /bin/bash latexuser

# Create standard workspace mount points
RUN mkdir -p /workspace /workspace/output /workspace/logs /workspace/assets && \
    chown -R latexuser:latexgroup /workspace

# Copy compiler entrypoint script
COPY compile.sh /usr/local/bin/compile.sh
RUN chmod +x /usr/local/bin/compile.sh && \
    chown latexuser:latexgroup /usr/local/bin/compile.sh

WORKDIR /workspace
USER latexuser

# Default entrypoint executes controlled compilation script
ENTRYPOINT ["/usr/local/bin/compile.sh"]
CMD ["main.tex"]
