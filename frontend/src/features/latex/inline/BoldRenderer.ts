export class BoldRenderer {
  public static wrap(content: string): string {
    if (!content) return '';
    return `\\textbf{${content}}`;
  }
}
