export class UnderlineRenderer {
  public static wrap(content: string): string {
    if (!content) return '';
    return `\\underline{${content}}`;
  }
}
