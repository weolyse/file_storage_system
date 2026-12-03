"""Render editable MVP JSON diagrams to standalone SVG using only Python stdlib."""
import json
from pathlib import Path
from html import escape


def render(path):
    data = json.loads(path.read_text())
    nodes, edges = data['nodes'], data['edges']
    width, box_width, step = 1280, 730, 210
    height = 100 + step * len(nodes)
    svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" role="img">',
           f'<title>{escape(data["title"])}</title>',
           '<rect width="100%" height="100%" fill="#f8fafc"/>',
           '<defs><marker id="arrow" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto"><path d="M0 0 L8 4 L0 8 Z" fill="#475569"/></marker></defs>',
           f'<text x="30" y="35" font-family="sans-serif" font-size="24" fill="#0f172a">{escape(data["title"])}</text>']
    for i, (a,b,label) in enumerate(edges):
        assert 0 <= a < len(nodes) and 0 <= b < len(nodes)
        x = 790 + i * 32
        y1, y2 = 145 + a*step, 145 + b*step
        svg.append(f'<path d="M760 {y1} H{x} V{y2} H760" fill="none" stroke="#475569" marker-end="url(#arrow)"/>')
        svg.append(f'<text x="{x+5}" y="{min(y1,y2)+20}" transform="rotate(90 {x+5} {min(y1,y2)+20})" font-family="sans-serif" font-size="13" fill="#334155">{escape(label)}</text>')
    for i, node in enumerate(nodes):
        y = 65 + i*step
        svg.append(f'<rect x="30" y="{y}" width="{box_width}" height="175" rx="9" fill="white" stroke="#2563eb"/>')
        for j, line in enumerate(node.splitlines()):
            svg.append(f'<text x="45" y="{y+25+j*21}" font-family="sans-serif" font-size="15" fill="#0f172a">{escape(line)}</text>')
    svg.append('</svg>')
    path.with_suffix('.svg').write_text('\n'.join(svg)+'\n')


if __name__ == '__main__':
    for path in sorted(Path(__file__).parent.glob('mvp-*.json')):
        render(path)
