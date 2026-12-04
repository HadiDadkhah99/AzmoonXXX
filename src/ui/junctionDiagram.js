// رسم دیاگرام شماتیک دو‌بعدی از بالا برای سوالات حق تقدم، میدان و چراغ راهنمایی در آزمون استاندارد

const COLOR_MAP = {
  red: '#dc2626',
  blue: '#2563eb',
  green: '#16a34a',
  yellow: '#f59e0b',
  white: '#f8fafc',
  silver: '#94a3b8',
  orange: '#f97316',
  purple: '#7c3aed',
};

function resolveVehicleColor(colorName, type) {
  if (type === 'taxi') return '#f59e0b';
  if (type === 'ambulance') return '#f8fafc';
  if (type === 'police') return '#1e3a8a';
  if (type === 'fire') return '#dc2626';
  return COLOR_MAP[colorName] || '#2563eb';
}

function drawTopDownVehicle(ctx, x, y, angle, opts = {}) {
  const {
    color = '#2563eb',
    type = 'car',
    turn = 'straight',
    isPlayer = false,
    label = '',
  } = opts;

  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(angle);

  const isMoto = type === 'motorcycle';
  const w = isMoto ? 10 : 18;
  const h = isMoto ? 22 : 34;

  // حلقه مشخص‌کننده خودروی بازیکن
  if (isPlayer) {
    ctx.beginPath();
    ctx.arc(0, 0, 24, 0, Math.PI * 2);
    ctx.fillStyle = 'rgba(22, 146, 214, 0.22)';
    ctx.fill();
    ctx.lineWidth = 2;
    ctx.strokeStyle = '#1692d6';
    ctx.stroke();
  }

  // سایه خودرو
  ctx.fillStyle = 'rgba(15, 23, 42, 0.35)';
  ctx.beginPath();
  ctx.roundRect(-w / 2 + 2, -h / 2 + 2, w, h, 5);
  ctx.fill();

  // بدنه اصلی
  ctx.fillStyle = color;
  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 1.4;
  ctx.beginPath();
  ctx.roundRect(-w / 2, -h / 2, w, h, isMoto ? 4 : 5);
  ctx.fill();
  ctx.stroke();

  if (!isMoto) {
    // شیشه جلو و سقف
    ctx.fillStyle = '#1e293b';
    ctx.beginPath();
    ctx.roundRect(-w / 2 + 2.5, -h / 2 + 6, w - 5, 16, 3);
    ctx.fill();

    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.roundRect(-w / 2 + 3.5, -h / 2 + 11, w - 7, 10, 2);
    ctx.fill();

    // نوار خودروی امدادی / تاکسی
    if (type === 'ambulance' || type === 'police' || type === 'fire') {
      ctx.fillStyle = type === 'police' ? '#38bdf8' : '#ef4444';
      ctx.fillRect(-w / 2 + 3, -2, w - 6, 4);
    } else if (type === 'taxi') {
      ctx.fillStyle = '#0f172a';
      ctx.fillRect(-w / 2 + 4, -2, w - 8, 3);
    }
  }

  // چراغ‌های جلو
  ctx.fillStyle = '#fef08a';
  ctx.fillRect(-w / 2 + 2, -h / 2, 4, 2.5);
  ctx.fillRect(w / 2 - 6, -h / 2, 4, 2.5);

  // فلش جهت حرکت روی خودرو
  ctx.strokeStyle = '#ffffff';
  ctx.fillStyle = '#ffffff';
  ctx.lineWidth = 2;
  ctx.beginPath();
  if (turn === 'left') {
    ctx.moveTo(0, -h / 2 - 4);
    ctx.lineTo(0, -h / 2 - 14);
    ctx.lineTo(-9, -h / 2 - 14);
  } else if (turn === 'right') {
    ctx.moveTo(0, -h / 2 - 4);
    ctx.lineTo(0, -h / 2 - 14);
    ctx.lineTo(9, -h / 2 - 14);
  } else {
    ctx.moveTo(0, -h / 2 - 4);
    ctx.lineTo(0, -h / 2 - 18);
  }
  ctx.stroke();

  // نوک فلش
  ctx.beginPath();
  if (turn === 'left') {
    ctx.moveTo(-12, -h / 2 - 14);
    ctx.lineTo(-7, -h / 2 - 18);
    ctx.lineTo(-7, -h / 2 - 10);
  } else if (turn === 'right') {
    ctx.moveTo(12, -h / 2 - 14);
    ctx.lineTo(7, -h / 2 - 18);
    ctx.lineTo(7, -h / 2 - 10);
  } else {
    ctx.moveTo(0, -h / 2 - 22);
    ctx.lineTo(-4, -h / 2 - 15);
    ctx.lineTo(4, -h / 2 - 15);
  }
  ctx.closePath();
  ctx.fill();

  ctx.restore();

  if (label) {
    ctx.save();
    ctx.font = '700 11px Vazirmatn, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    const textW = ctx.measureText(label).width + 10;
    ctx.fillStyle = isPlayer ? '#1692d6' : 'rgba(15, 23, 42, 0.82)';
    ctx.beginPath();
    ctx.roundRect(x - textW / 2, y + 22, textW, 17, 6);
    ctx.fill();
    ctx.fillStyle = '#ffffff';
    ctx.fillText(label, x, y + 31);
    ctx.restore();
  }
}

function drawTrafficLightIndicator(ctx, x, y, lightColor = 'red') {
  ctx.save();
  ctx.fillStyle = '#0f172a';
  ctx.strokeStyle = '#cbd5e1';
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  ctx.roundRect(x - 9, y - 20, 18, 40, 5);
  ctx.fill();
  ctx.stroke();

  const colors = ['red', 'yellow', 'green'];
  const hexes = { red: '#ef4444', yellow: '#facc15', green: '#22c55e' };
  const active = lightColor === 'flashing_red' ? 'red' : lightColor === 'flashing_yellow' ? 'yellow' : lightColor;

  colors.forEach((c, i) => {
    ctx.beginPath();
    ctx.arc(x, y - 12 + i * 12, 4, 0, Math.PI * 2);
    ctx.fillStyle = active === c ? hexes[c] : '#334155';
    ctx.fill();
  });
  ctx.restore();
}

export function renderQuestionDiagram(canvas, q) {
  if (!canvas || !q) return false;
  const ctx = canvas.getContext('2d');
  if (!ctx) return false;

  const size = 240;
  if (canvas.width !== size || canvas.height !== size) {
    canvas.width = size;
    canvas.height = size;
  }

  const cfg = q.sceneConfig || {};
  const cx = size / 2;
  const cy = size / 2;

  ctx.clearRect(0, 0, size, size);

  // پس‌زمینه چمن/محیط اطراف
  ctx.fillStyle = '#4a614d';
  ctx.fillRect(0, 0, size, size);

  if (q.scenarioType === 'roundabout') {
    const roadW = 54;
    // بازوهای ۴گانه
    ctx.fillStyle = '#334155';
    ctx.fillRect(cx - roadW / 2, 0, roadW, size);
    ctx.fillRect(0, cy - roadW / 2, size, roadW);

    // حلقه میدان
    ctx.beginPath();
    ctx.arc(cx, cy, 62, 0, Math.PI * 2);
    ctx.fillStyle = '#334155';
    ctx.fill();

    // خط‌کشی دور میدان
    ctx.beginPath();
    ctx.arc(cx, cy, 45, 0, Math.PI * 2);
    ctx.strokeStyle = 'rgba(255,255,255,0.45)';
    ctx.setLineDash([6, 6]);
    ctx.lineWidth = 1.5;
    ctx.stroke();
    ctx.setLineDash([]);

    // جزیره مرکزی میدان
    ctx.beginPath();
    ctx.arc(cx, cy, 24, 0, Math.PI * 2);
    ctx.fillStyle = '#3b7a4a';
    ctx.fill();
    ctx.lineWidth = 3;
    ctx.strokeStyle = '#cbd5e1';
    ctx.stroke();

    // خطوط محور بازوها
    ctx.strokeStyle = '#f8fafc';
    ctx.lineWidth = 1.5;
    ctx.setLineDash([5, 5]);
    ctx.beginPath();
    ctx.moveTo(cx, 0);
    ctx.lineTo(cx, cy - 62);
    ctx.moveTo(cx, cy + 62);
    ctx.lineTo(cx, size);
    ctx.moveTo(0, cy);
    ctx.lineTo(cx - 62, cy);
    ctx.moveTo(cx + 62, cy);
    ctx.lineTo(size, cy);
    ctx.stroke();
    ctx.setLineDash([]);

    // خودروی داخل میدان
    if (cfg.circulatingCar) {
      const r = cfg.circulatingLane === 'inner' ? 35 : 50;
      drawTopDownVehicle(ctx, cx - r * 0.72, cy - r * 0.65, Math.PI * 0.75, {
        color: resolveVehicleColor(cfg.circulatingColor, cfg.circulatingType),
        type: cfg.circulatingType || 'car',
        turn: 'straight',
      });
    }
    if (cfg.secondCirculatingCar) {
      drawTopDownVehicle(ctx, cx + 44, cy - 16, Math.PI * 0.12, {
        color: resolveVehicleColor(cfg.secondCirculatingColor, 'car'),
        type: 'car',
        turn: 'straight',
      });
    }
    if (cfg.waitingArmCar) {
      const arm = cfg.waitingArm || 'east';
      if (arm === 'east') {
        drawTopDownVehicle(ctx, cx + 82, cy - 13, -Math.PI / 2, {
          color: resolveVehicleColor(cfg.waitingArmColor, cfg.waitingArmType),
          type: cfg.waitingArmType || 'car',
          turn: cfg.waitingArmTurn || 'straight',
        });
      } else if (arm === 'north') {
        drawTopDownVehicle(ctx, cx - 13, cy - 82, Math.PI, {
          color: resolveVehicleColor(cfg.waitingArmColor, cfg.waitingArmType),
          type: cfg.waitingArmType || 'car',
          turn: cfg.waitingArmTurn || 'straight',
        });
      } else {
        drawTopDownVehicle(ctx, cx - 82, cy + 13, Math.PI / 2, {
          color: resolveVehicleColor(cfg.waitingArmColor, cfg.waitingArmType),
          type: cfg.waitingArmType || 'car',
          turn: cfg.waitingArmTurn || 'straight',
        });
      }
    }

    drawTopDownVehicle(ctx, cx + 13, cy + 84, 0, {
      color: '#f1f5f9',
      isPlayer: true,
      turn: cfg.exitTurn || 'straight',
      label: 'شما',
    });
    return true;
  }

  // تقاطع یا سه‌راهی یا چراغ راهنمایی
  const isTJunction = cfg.kind === 't_junction';
  const roadV = cfg.kind === 'main_vs_side' && cfg.yieldForPlayer ? 44 : 58;
  const roadH = cfg.kind === 'main_vs_side' && cfg.yieldForPlayer ? 66 : 58;

  ctx.fillStyle = '#334155';
  if (isTJunction) {
    ctx.fillRect(0, cy - roadH / 2, size, roadH);
    ctx.fillRect(cx - roadV / 2, cy, roadV, size - cy);
  } else {
    ctx.fillRect(cx - roadV / 2, 0, roadV, size);
    ctx.fillRect(0, cy - roadH / 2, size, roadH);
  }

  // خط وسط خیابان‌ها
  ctx.strokeStyle = cfg.kind === 'main_vs_side' ? '#facc15' : '#e2e8f0';
  ctx.lineWidth = 1.6;
  ctx.setLineDash([6, 6]);
  ctx.beginPath();
  if (!isTJunction) {
    ctx.moveTo(cx, 0);
    ctx.lineTo(cx, cy - roadH / 2);
  }
  ctx.moveTo(cx, cy + roadH / 2);
  ctx.lineTo(cx, size);
  ctx.moveTo(0, cy);
  ctx.lineTo(cx - roadV / 2, cy);
  ctx.moveTo(cx + roadV / 2, cy);
  ctx.lineTo(size, cy);
  ctx.stroke();
  ctx.setLineDash([]);

  // ریل تراموا در صورت وجود
  if (cfg.tram) {
    ctx.strokeStyle = '#94a3b8';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(0, cy - 6);
    ctx.lineTo(size, cy - 6);
    ctx.moveTo(0, cy + 6);
    ctx.lineTo(size, cy + 6);
    ctx.stroke();
  }

  // خط عابر پیاده
  if (cfg.pedestrian || q.scenarioType === 'traffic_light') {
    ctx.fillStyle = 'rgba(248, 250, 252, 0.78)';
    for (let px = cx - roadV / 2 + 4; px < cx + roadV / 2 - 4; px += 8) {
      ctx.fillRect(px, cy + roadH / 2 + 4, 4, 12);
    }
  }

  // چراغ راهنمایی
  if (q.scenarioType === 'traffic_light') {
    drawTrafficLightIndicator(ctx, cx + roadV / 2 + 16, cy + roadH / 2 + 14, cfg.lightColor || 'red');
  }

  // عابر پیاده
  if (cfg.pedestrian) {
    ctx.save();
    ctx.beginPath();
    ctx.arc(cx - 10, cy + roadH / 2 + 10, 6, 0, Math.PI * 2);
    ctx.fillStyle = '#f59e0b';
    ctx.fill();
    ctx.strokeStyle = '#ffffff';
    ctx.lineWidth = 1.5;
    ctx.stroke();
    ctx.restore();
  }

  // خودروی سمت راست
  if (cfg.rightCar) {
    drawTopDownVehicle(ctx, cx + roadV / 2 + 34, cy - 13, -Math.PI / 2, {
      color: resolveVehicleColor(cfg.rightColor, cfg.rightType),
      type: cfg.rightType || 'car',
      turn: cfg.rightCarTurn || 'straight',
    });
  }

  // خودروی سمت چپ
  if (cfg.leftCar) {
    drawTopDownVehicle(ctx, cx - roadV / 2 - 34, cy + 13, Math.PI / 2, {
      color: resolveVehicleColor(cfg.leftColor, cfg.leftType),
      type: cfg.leftType || 'car',
      turn: cfg.leftCarTurn || 'straight',
    });
  }

  // خودروی روبرو
  if (cfg.frontCar && !isTJunction) {
    drawTopDownVehicle(ctx, cx - 13, cy - roadH / 2 - 34, Math.PI, {
      color: resolveVehicleColor(cfg.frontColor, cfg.frontType),
      type: cfg.frontType || 'car',
      turn: cfg.frontCarTurn || 'straight',
    });
  }

  // خودروی شما
  drawTopDownVehicle(ctx, cx + 13, cy + roadH / 2 + 38, 0, {
    color: '#f1f5f9',
    isPlayer: true,
    turn: cfg.playerTurn || 'straight',
    label: 'شما',
  });

  return true;
}
