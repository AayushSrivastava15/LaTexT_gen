import { LatexEscaper } from '../LatexEscaper';

export class LinkRenderer {
  public static wrap(content: string, rawHref: string): string {
    const escapedUrl = LatexEscaper.escapeUrl(rawHref);
    return `\\href{${escapedUrl}}{${content}}`;
  }
}
