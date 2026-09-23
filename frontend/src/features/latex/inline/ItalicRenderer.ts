export class ItalicRenderer {
  public static wrap(content: string): string {
    if (!content) return '';
    return `\\textit{${content}}`;
  }
}
