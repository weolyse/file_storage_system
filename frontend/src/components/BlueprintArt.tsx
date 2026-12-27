import { useId, type PointerEvent } from "react";

export function WorkspaceDrawing() {
  const id = useId().replace(/:/g, "");
  const paint = (name: string) => `url(#${id}-${name})`;

  function move(event: PointerEvent<SVGSVGElement>) {
    if (event.pointerType === "touch") return;
    const bounds = event.currentTarget.getBoundingClientRect();
    const x = (event.clientX - bounds.left) / bounds.width - 0.5;
    const y = (event.clientY - bounds.top) / bounds.height - 0.5;
    event.currentTarget.style.setProperty("--tilt-x", `${-y * 12}deg`);
    event.currentTarget.style.setProperty("--tilt-y", `${x * 14}deg`);
  }

  function reset(event: PointerEvent<SVGSVGElement>) {
    event.currentTarget.style.removeProperty("--tilt-x");
    event.currentTarget.style.removeProperty("--tilt-y");
  }

  return (
    <svg className="workspace-drawing" viewBox="0 0 560 470" fill="none" aria-hidden="true"
      onPointerMove={move} onPointerLeave={reset} onPointerCancel={reset}>
      <defs>
        <linearGradient id={`${id}-glass`} x1="130" y1="90" x2="350" y2="325" gradientUnits="userSpaceOnUse">
          <stop stopColor="#d2f4ff" /><stop offset=".32" stopColor="#77c9ff" /><stop offset="1" stopColor="#3978f0" />
        </linearGradient>
        <linearGradient id={`${id}-face`} x1="160" y1="135" x2="365" y2="365" gradientUnits="userSpaceOnUse">
          <stop stopColor="#64b9ff" /><stop offset=".5" stopColor="#316eeb" /><stop offset="1" stopColor="#253bb1" />
        </linearGradient>
        <linearGradient id={`${id}-edge`} x1="110" y1="250" x2="410" y2="330" gradientUnits="userSpaceOnUse">
          <stop stopColor="#4b9fff" /><stop offset="1" stopColor="#192e91" />
        </linearGradient>
        <radialGradient id={`${id}-light`}>
          <stop stopColor="#80caff" stopOpacity=".4" /><stop offset="1" stopColor="#80caff" stopOpacity="0" />
        </radialGradient>
      </defs>
      <ellipse cx="280" cy="235" rx="250" ry="220" fill={paint("light")} />
      <g stroke="#9ad7ff" strokeOpacity=".48" strokeWidth="1" strokeDasharray="4 7">
        <path d="m57 326 222 128 225-130M78 314l201 116 204-118M102 300l178 103 180-104" />
        <path d="M121 132v183M435 135v177M281 40v160M155 111l126-73 153 88" />
      </g>
      <g stroke="#b7e5ff" strokeOpacity=".85" strokeWidth="1.5">
        <path d="M57 179h20m-10-10v20M483 233h20m-10-10v20M93 354l8-14m-4 7 162 94m-4-7 8 14M300 440l161-93m-165 86 8 14m153-107 8 14" />
      </g>
      <g className="vault-base" strokeLinejoin="round">
        <path d="m106 316 174-100 174 100-174 101z" fill={paint("edge")} stroke="#9cd9ff" strokeWidth="2" />
        <path d="m106 316 174 101v13L106 329z" fill="#2957bb" stroke="#8fd1ff" strokeWidth="1.5" />
        <path d="m280 417 174-101v13l-174 101z" fill="#1a318d" stroke="#8fd1ff" strokeWidth="1.5" />
        <path d="m128 316 152-88 152 88-152 88z" stroke="#a6dfff" strokeOpacity=".65" />
      </g>
      {[
        { x: 245, y: 63 },
        { x: 211, y: 83 },
        { x: 177, y: 103 },
        { x: 143, y: 123 },
      ].map(({ x, y }, index) => (
        <g key={x} className="vault-sheet" stroke="#bceaff" strokeWidth="1.7" strokeLinejoin="round">
          <path d={`M${x} ${y}l146 84v168l-146-84z`} fill={paint("face")} />
          <path d={`M${x} ${y}l13-8 146 84-13 8z`} fill={paint("glass")} />
          <path d={`M${x + 146} ${y + 84}l13-8v168l-13 8z`} fill="#2447ae" />
          {index === 3 && <>
            <path d="m160 151 111 64v130l-111-64z" fill="#214ab7" fillOpacity=".55" />
            <path d="m174 180 79 46m-79-28 79 46m-79-28 50 29" stroke="#a7ddff" strokeWidth="2" />
          </>}
        </g>
      ))}
    </svg>
  );
}
