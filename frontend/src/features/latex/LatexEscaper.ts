/**
 * Dedicated LaTeX character escaper.
 * Safely escapes LaTeX reserved and control characters in user-provided content.
 */

const ESCAPE_MAP: Record<string, string> = {
  '\\': '\\textbackslash{}',
  '&': '\\&',
  '%': '\\%',
  '$': '\\$',
  '#': '\\#',
  '_': '\\_',
  '{': '\\{',
  '}': '\\}',
  '~': '\\textasciitilde{}',
  '^': '\\textasciicircum{}',
};

const ESCAPE_REGEX = /[\\&%$#_{}~^]/g;

export class LatexEscaper {
  /**
   * Escapes standard text strings for LaTeX.
   * Single-pass regex replacement guarantees that generated commands
   * (such as \textbackslash{}) are never corrupted by subsequent character replacements.
   */
  public static escape(text: string): string {
    if (!text) return '';
    return text.replace(ESCAPE_REGEX, (char) => ESCAPE_MAP[char] ?? char);
  }

  /**
   * Escapes a URL intended for \href{url}{...}.
   * Converts backslashes to forward slashes first, then escapes %, &, and #.
   */
  public static escapeUrl(url: string): string {
    if (!url) return '';
    return url
      .replace(/\\/g, '/')
      .replace(/%/g, '\\%')
      .replace(/&/g, '\\&')
      .replace(/#/g, '\\#');
  }
}
