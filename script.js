const canvas = document.getElementById("portrait");
const ctx = canvas.getContext("2d");
const N = 80;          // dots across the picture
const dots = [];
const img = new Image();

img.onload = function () {
  // Make a tiny copy of the photo and read its colors
  const small = document.createElement("canvas");
  small.width = small.height = N;
  const s = small.getContext("2d");
  const side = Math.min(img.width, img.height);
  s.drawImage(img, (img.width - side) / 2, 0, side, side, 0, 0, N, N);
  const p = s.getImageData(0, 0, N, N).data;

  const light = (x, y) => {
    const i = (y * N + x) * 4;
    return 0.299 * p[i] + 0.587 * p[i + 1] + 0.114 * p[i + 2];
  };
  const corner = (x, y, c) => p[(y * N + x) * 4 + c];

  for (let y = 1; y < N - 1; y++) {
    for (let x = 1; x < N - 1; x++) {
      const i = (y * N + x) * 4;
      const fromBackground = Math.hypot(
        ...[0, 1, 2].map(c => p[i + c] - (corner(2, 2, c) + corner(N - 3, 2, c)) / 2)
      );
      const edge = Math.abs(light(x + 1, y) - light(x - 1, y)) +
                   Math.abs(light(x, y + 1) - light(x, y - 1));
      let power = 0;
      if (edge > 34) power = Math.min(1, edge / 110 + 0.25);
      else if (fromBackground > 60 && light(x, y) < 70 && (x + y) % 2 === 0) power = 0.45;
      else if (fromBackground > 60 && x % 2 === 0 && y % 2 === 0) power = 0.22;

      if (power) {
        dots.push({
          x: x * 6.5 + 3, y: y * 6.5 + 3, power,
          startX: Math.random() * 520, startY: Math.random() * 520,
          delay: Math.random() * 0.8
        });
      }
    }
  }
  requestAnimationFrame(draw);
};

function draw(time) {
  const t = (time / 1000) % 8;            // repeats every 8 seconds
  ctx.clearRect(0, 0, 520, 520);
  const wave = ((t - 3) / 2.5) * 700;     // the shine that moves down

  for (const d of dots) {
    let move = Math.min(1, Math.max(0, (t - d.delay) / 1.8));
    if (t > 7) move = 8 - t;              // scatter at the end
    move = 1 - Math.pow(1 - move, 3);     // smooth slow-down

    const x = d.startX + (d.x - d.startX) * move;
    const y = d.startY + (d.y - d.startY) * move;
    const shine = Math.max(0, 1 - Math.abs(d.y - wave) / 60);

    ctx.globalAlpha = Math.min(1, (0.3 + 0.7 * d.power) * move + shine * 0.5);
    ctx.fillStyle = shine > 0.5 ? "#b5ecff" : "#3db8f5";
    ctx.beginPath();
    ctx.arc(x, y, (0.5 + d.power * 0.9) * 2 + shine, 0, Math.PI * 2);
    ctx.fill();
  }
  requestAnimationFrame(draw);
}

img.src = "photo.jpg";