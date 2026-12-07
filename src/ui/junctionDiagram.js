// رسم دیاگرام شماتیک دو‌بعدی از بالا برای سوالات حق تقدم، میدان و چراغ راهنمایی در آزمون استاندارد

const COLOR_MAP = {
  red: '#dc2626',
  blue: '#2563eb',
  green: '#16a34a',
  yellow: '#facc15',
  white: '#f8fafc',
  silver: '#94a3b8',
  orange: '#f97316',
  purple: '#7c3aed',
  brown: '#78350f',
  black: '#111827',
  cyan: '#06b6d4',
};

function resolveVehicleColor(colorName, type) {
  if (type === 'taxi') return '#f59e0b';
  if (type === 'ambulance') return '#f8fafc';
  if (type === 'police') return '#f8fafc';
  if (type === 'fire') return '#dc2626';
  return COLOR_MAP[colorName] || '#2563eb';
}

function hasArm(arms, target) {
  if (!arms || typeof arms !== 'string') return false;
  return arms
    .split(',')
    .map((p) => p.trim())
    .includes(target);
}

function drawYieldSign(ctx, sx, sy) {
  ctx.beginPath();
  ctx.moveTo(sx - 9, sy - 7);
  ctx.lineTo(sx + 9, sy - 7);
  ctx.lineTo(sx, sy + 9);
  ctx.closePath();
  ctx.fillStyle = '#ffffff';
  ctx.fill();
  ctx.strokeStyle = '#dc2626';
  ctx.lineWidth = 2.6;
  ctx.stroke();
}

function drawStopSign(ctx, sx, sy) {
  const r = 9.5;
  ctx.beginPath();
  for (let i = 0; i < 8; i++) {
    const ang = ((22.5 + i * 45) * Math.PI) / 180;
    const px = sx + Math.cos(ang) * r;
    const py = sy + Math.sin(ang) * r;
    if (i === 0) ctx.moveTo(px, py);
    else ctx.lineTo(px, py);
  }
  ctx.closePath();
  ctx.fillStyle = '#dc2626';
  ctx.fill();
  ctx.strokeStyle = '#ffffff';
  ctx.lineWidth = 1.5;
  ctx.stroke();

  ctx.fillStyle = '#ffffff';
  ctx.font = '700 6.2px Vazirmatn, sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText('ایست', sx, sy + 0.5);
}

function drawPrioritySign(ctx, sx, sy) {
  ctx.beginPath();
  ctx.moveTo(sx, sy - 9);
  ctx.lineTo(sx + 9, sy);
  ctx.lineTo(sx, sy + 9);
  ctx.lineTo(sx - 9, sy);
  ctx.closePath();
  ctx.fillStyle = '#ffffff';
  ctx.fill();
  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 1.4;
  ctx.stroke();

  ctx.beginPath();
  ctx.moveTo(sx, sy - 5.5);
  ctx.lineTo(sx + 5.5, sy);
  ctx.lineTo(sx, sy + 5.5);
  ctx.lineTo(sx - 5.5, sy);
  ctx.closePath();
  ctx.fillStyle = '#facc15';
  ctx.fill();
}

function drawArmSigns(ctx, cx, cy, roadV, roadH, cfg) {
  if (hasArm(cfg.yieldArms, 'ns') || hasArm(cfg.yieldArms, 'bottom')) {
    drawYieldSign(ctx, cx + roadV / 2 + 13, cy + roadH / 2 + 13);
  }
  if (hasArm(cfg.yieldArms, 'ns') || hasArm(cfg.yieldArms, 'top')) {
    drawYieldSign(ctx, cx - roadV / 2 - 13, cy - roadH / 2 - 13);
  }
  if (hasArm(cfg.yieldArms, 'ew') || hasArm(cfg.yieldArms, 'right')) {
    drawYieldSign(ctx, cx + roadV / 2 + 13, cy - roadH / 2 - 13);
  }
  if (hasArm(cfg.yieldArms, 'ew') || hasArm(cfg.yieldArms, 'left')) {
    drawYieldSign(ctx, cx - roadV / 2 - 13, cy + roadH / 2 + 13);
  }

  if (hasArm(cfg.stopArms, 'ns') || hasArm(cfg.stopArms, 'bottom')) {
    drawStopSign(ctx, cx + roadV / 2 + 13, cy + roadH / 2 + 13);
  }
  if (hasArm(cfg.stopArms, 'ns') || hasArm(cfg.stopArms, 'top')) {
    drawStopSign(ctx, cx - roadV / 2 - 13, cy - roadH / 2 - 13);
  }
  if (hasArm(cfg.stopArms, 'ew') || hasArm(cfg.stopArms, 'right')) {
    drawStopSign(ctx, cx + roadV / 2 + 13, cy - roadH / 2 - 13);
  }
  if (hasArm(cfg.stopArms, 'ew') || hasArm(cfg.stopArms, 'left')) {
    drawStopSign(ctx, cx - roadV / 2 - 13, cy + roadH / 2 + 13);
  }

  if (hasArm(cfg.priorityArms, 'ew') || hasArm(cfg.priorityArms, 'right')) {
    drawPrioritySign(ctx, cx + roadV / 2 + 13, cy - roadH / 2 - 13);
  }
  if (hasArm(cfg.priorityArms, 'ew') || hasArm(cfg.priorityArms, 'left')) {
    drawPrioritySign(ctx, cx - roadV / 2 - 13, cy + roadH / 2 + 13);
  }
  if (hasArm(cfg.priorityArms, 'ns')) {
    drawPrioritySign(ctx, cx + roadV / 2 + 13, cy + roadH / 2 + 13);
    drawPrioritySign(ctx, cx - roadV / 2 - 13, cy - roadH / 2 - 13);
  }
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

  if (type === 'motorcycle' || type === 'bicycle') {
    const isBike = type === 'bicycle';
    const wHalf = isBike ? 1.4 : 2.2;
    ctx.fillStyle = '#0f172a';
    ctx.beginPath();
    ctx.roundRect(-wHalf, -15, wHalf * 2, 9, 1.2);
    ctx.roundRect(-wHalf, 6, wHalf * 2, 9, 1.2);
    ctx.fill();

    ctx.strokeStyle = isBike ? '#38bdf8' : '#cbd5e1';
    ctx.lineWidth = isBike ? 1.8 : 2.2;
    ctx.beginPath();
    ctx.moveTo(isBike ? -5.5 : -7, -8);
    ctx.lineTo(isBike ? 5.5 : 7, -8);
    ctx.stroke();

    ctx.fillStyle = isBike ? '#06b6d4' : color;
    ctx.beginPath();
    ctx.roundRect(isBike ? -2.0 : -3.8, -9, isBike ? 4.0 : 7.6, 19, 2.5);
    ctx.fill();

    ctx.beginPath();
    ctx.arc(0, 0, isBike ? 3.4 : 4.6, 0, Math.PI * 2);
    ctx.fillStyle = isBike ? '#38bdf8' : '#f8fafc';
    ctx.fill();
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 1.2;
    ctx.stroke();
  } else if (type === 'truck' || type === 'bus' || type === 'fire') {
    const isBus = type === 'bus';
    const isFire = type === 'fire';
    ctx.fillStyle = isFire ? '#dc2626' : color;
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.roundRect(-10.5, -20, 21, 40, 4);
    ctx.fill();
    ctx.stroke();

    if (isFire) {
      ctx.fillStyle = '#e2e8f0';
      ctx.fillRect(-3.5, -4, 7, 20);
      ctx.fillStyle = '#3b82f6';
      ctx.fillRect(-7, -13, 14, 4);
    } else if (isBus) {
      ctx.fillStyle = '#0f172a';
      ctx.fillRect(-8, -17, 16, 5);
      ctx.fillStyle = '#cbd5e1';
      ctx.fillRect(-7, -8, 14, 22);
    } else {
      ctx.fillStyle = '#f8fafc';
      ctx.fillRect(-8.5, -4, 17, 22);
      ctx.strokeStyle = '#475569';
      ctx.lineWidth = 1;
      ctx.strokeRect(-8.5, -4, 17, 22);
    }
  } else {
    // شکل ساده و تمیز خودرو مطابق دیاگرام اصلی
    ctx.fillStyle = type === 'police' ? '#f8fafc' : color;
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.roundRect(-9, -17, 18, 34, 5);
    ctx.fill();
    ctx.stroke();

    if (type === 'ambulance') {
      ctx.fillStyle = '#dc2626';
      ctx.fillRect(-5, -1.5, 10, 3);
      ctx.fillRect(-1.5, -5, 3, 10);
    } else if (type === 'police') {
      ctx.fillStyle = '#059669';
      ctx.fillRect(-8.2, -5.5, 16.4, 11);
      ctx.fillRect(-2.4, -15, 4.8, 8.5);
      ctx.fillStyle = '#dc2626';
      ctx.fillRect(-7.2, -2, 7.2, 4);
      ctx.fillStyle = '#2563eb';
      ctx.fillRect(0, -2, 7.2, 4);
      ctx.strokeStyle = '#0f172a';
      ctx.lineWidth = 0.8;
      ctx.strokeRect(-7.2, -2, 14.4, 4);
    } else if (type === 'taxi') {
      ctx.fillStyle = '#0f172a';
      ctx.fillRect(-4.5, -3, 9, 4.5);
    }
  }

  // فلش جهت حرکت خودرو (زرد روشن با حاشیه تیره و اندازه واضح)
  const isHeavyVehicle = type === 'truck' || type === 'bus' || type === 'fire';
  const startY = isHeavyVehicle ? -22 : -20;

  const traceShaft = () => {
    ctx.beginPath();
    ctx.moveTo(0, startY);
    if (turn === 'left') {
      ctx.lineTo(0, startY - 6);
      ctx.quadraticCurveTo(0, startY - 12, -6, startY - 12);
      ctx.lineTo(-13, startY - 12);
    } else if (turn === 'right') {
      ctx.lineTo(0, startY - 6);
      ctx.quadraticCurveTo(0, startY - 12, 6, startY - 12);
      ctx.lineTo(13, startY - 12);
    } else {
      ctx.lineTo(0, startY - 15);
    }
  };

  const traceHead = () => {
    ctx.beginPath();
    if (turn === 'left') {
      ctx.moveTo(-19.5, startY - 12);
      ctx.lineTo(-11, startY - 17);
      ctx.lineTo(-11, startY - 7);
    } else if (turn === 'right') {
      ctx.moveTo(19.5, startY - 12);
      ctx.lineTo(11, startY - 17);
      ctx.lineTo(11, startY - 7);
    } else {
      ctx.moveTo(0, startY - 22);
      ctx.lineTo(-5.2, startY - 13);
      ctx.lineTo(5.2, startY - 13);
    }
    ctx.closePath();
  };

  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';

  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 4.2;
  traceShaft();
  ctx.stroke();
  traceHead();
  ctx.stroke();

  ctx.strokeStyle = '#fde047';
  ctx.fillStyle = '#fde047';
  ctx.lineWidth = 2.6;
  traceShaft();
  ctx.stroke();
  traceHead();
  ctx.fill();

  ctx.restore();

  if (label) {
    ctx.save();
    ctx.font = '700 10.5px Vazirmatn, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillStyle = '#1692d6';
    ctx.beginPath();
    ctx.roundRect(x - 16, y + 21, 32, 15, 5);
    ctx.fill();
    ctx.fillStyle = '#ffffff';
    ctx.fillText(label, x, y + 29);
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
  const active =
    lightColor === 'flashing_red' ? 'red' : lightColor === 'flashing_yellow' ? 'yellow' : lightColor;

  colors.forEach((c, i) => {
    ctx.beginPath();
    ctx.arc(x, y - 12 + i * 12, 4, 0, Math.PI * 2);
    ctx.fillStyle = active === c ? hexes[c] : '#334155';
    ctx.fill();
  });
  ctx.restore();
}

function drawTrafficLightArrowDiagram(ctx, cfg) {
  ctx.fillStyle = '#e2e8f0';
  ctx.fillRect(0, 0, 240, 240);

  ctx.fillStyle = '#1e293b';
  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.roundRect(58, 24, 76, 192, 14);
  ctx.fill();
  ctx.stroke();

  ctx.fillStyle = '#334155';
  ctx.beginPath();
  ctx.arc(96, 62, 21, 0, Math.PI * 2);
  ctx.arc(96, 120, 21, 0, Math.PI * 2);
  ctx.fill();

  const greenMain = !cfg.lightColor || cfg.lightColor === 'green';
  ctx.fillStyle = greenMain ? '#22c55e' : '#ef4444';
  ctx.beginPath();
  ctx.arc(96, greenMain ? 178 : 62, 21, 0, Math.PI * 2);
  ctx.fill();
  if (!greenMain) {
    ctx.fillStyle = '#334155';
    ctx.beginPath();
    ctx.arc(96, 178, 21, 0, Math.PI * 2);
    ctx.fill();
  }

  ctx.fillStyle = '#1e293b';
  ctx.beginPath();
  ctx.roundRect(144, 152, 54, 52, 10);
  ctx.fill();
  ctx.stroke();

  ctx.fillStyle = cfg.arrowRight === 'green' ? '#22c55e' : '#ef4444';
  ctx.beginPath();
  ctx.arc(171, 178, 20, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#ffffff';
  ctx.beginPath();
  ctx.moveTo(158, 174);
  ctx.lineTo(172, 174);
  ctx.lineTo(172, 168);
  ctx.lineTo(184, 178);
  ctx.lineTo(172, 188);
  ctx.lineTo(172, 182);
  ctx.lineTo(158, 182);
  ctx.closePath();
  ctx.fill();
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

  if (q.scenarioType === 'traffic_light' && cfg.arrowRight != null) {
    drawTrafficLightArrowDiagram(ctx, cfg);
    return true;
  }

  // پس‌زمینه چمن/محیط اطراف
  ctx.fillStyle = '#4a614d';
  ctx.fillRect(0, 0, size, size);

  if (q.scenarioType === 'roundabout') {
    const roadW = 54;
    ctx.fillStyle = '#334155';
    ctx.fillRect(cx - roadW / 2, 0, roadW, size);
    ctx.fillRect(0, cy - roadW / 2, size, roadW);

    ctx.beginPath();
    ctx.arc(cx, cy, 62, 0, Math.PI * 2);
    ctx.fillStyle = '#334155';
    ctx.fill();

    // خط‌کشی دوخطه دور میدان
    ctx.save();
    ctx.strokeStyle = '#e2e8f0';
    ctx.lineWidth = 1.5;
    ctx.setLineDash([7, 7]);
    ctx.beginPath();
    ctx.arc(cx, cy, 42, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();

    ctx.beginPath();
    ctx.arc(cx, cy, 24, 0, Math.PI * 2);
    ctx.fillStyle = '#3b7a4a';
    ctx.fill();
    ctx.lineWidth = 3;
    ctx.strokeStyle = '#cbd5e1';
    ctx.stroke();

    if (cfg.circulatingCar) {
      const r = cfg.circulatingLane === 'inner' ? 34 : 50;
      const ccx = cx - r * 0.72;
      const ccy = cy - r * 0.65;
      drawTopDownVehicle(ctx, ccx, ccy, Math.PI * 0.75, {
        color: resolveVehicleColor(cfg.circulatingColor, cfg.circulatingType),
        type: cfg.circulatingType || 'car',
        turn: 'straight',
      });
      if (cfg.highlightArm === 'circulating') {
        ctx.strokeStyle = '#0f172a';
        ctx.lineWidth = 3.2;
        ctx.beginPath();
        ctx.arc(ccx, ccy, 25, 0, Math.PI * 2);
        ctx.stroke();
      }
    }
    if (cfg.secondCirculatingCar) {
      const r2 = cfg.circulatingLane === 'inner' ? 50 : 35;
      drawTopDownVehicle(ctx, cx + r2 * 0.72, cy - r2 * 0.65, -Math.PI * 0.25, {
        color: resolveVehicleColor(cfg.secondCirculatingColor, cfg.secondCirculatingType),
        type: cfg.secondCirculatingType || 'car',
        turn: 'straight',
      });
    }
    if (cfg.waitingArmCar) {
      const arm = cfg.waitingArm || 'east';
      let wx = cx + 82;
      let wy = cy - 13;
      let wa = -Math.PI / 2;
      if (arm === 'north') {
        wx = cx - 13;
        wy = cy - 84;
        wa = Math.PI;
      } else if (arm === 'west') {
        wx = cx - 82;
        wy = cy + 13;
        wa = Math.PI / 2;
      }
      drawTopDownVehicle(ctx, wx, wy, wa, {
        color: resolveVehicleColor(cfg.waitingArmColor, cfg.waitingArmType),
        type: cfg.waitingArmType || 'car',
        turn: cfg.waitingArmTurn || 'straight',
      });
    }

    const bottomCol =
      cfg.bottomColor || cfg.bottomType
        ? resolveVehicleColor(cfg.bottomColor, cfg.bottomType)
        : '#f1f5f9';
    const showPlayerBadge = !cfg.hidePlayerLabel;
    drawTopDownVehicle(ctx, cx + 13, cy + 84, 0, {
      color: bottomCol,
      type: cfg.bottomType || 'car',
      isPlayer: showPlayerBadge,
      turn: cfg.exitTurn || 'straight',
      label: showPlayerBadge ? 'شما' : '',
    });
    return true;
  }

  // تقاطع، سه‌راهی یا چراغ راهنمایی
  const isTJunction = cfg.kind === 't_junction';
  const isTJunctionEast = cfg.kind === 't_junction_east';
  const roadV = cfg.kind === 'main_vs_side' && cfg.yieldForPlayer ? 44 : 58;
  const roadH = cfg.kind === 'main_vs_side' && cfg.yieldForPlayer ? 66 : 58;

  ctx.fillStyle = '#334155';
  if (isTJunction) {
    ctx.fillRect(0, cy - roadH / 2, size, roadH);
    ctx.fillRect(cx - roadV / 2, cy, roadV, size - cy);
  } else if (isTJunctionEast) {
    ctx.fillRect(cx - roadV / 2, 0, roadV, size);
    ctx.fillRect(cx, cy - roadH / 2, size - cx, roadH);
  } else {
    ctx.fillRect(cx - roadV / 2, 0, roadV, size);
    ctx.fillRect(0, cy - roadH / 2, size, roadH);
  }

  // خط وسط خیابان‌ها
  ctx.strokeStyle = cfg.kind === 'main_vs_side' ? '#facc15' : '#e2e8f0';
  ctx.lineWidth = 2;
  ctx.setLineDash([12, 12]);
  ctx.beginPath();
  if (!isTJunction) {
    ctx.moveTo(cx, 0);
    ctx.lineTo(cx, cy - roadH / 2);
  }
  ctx.moveTo(cx, cy + roadH / 2);
  ctx.lineTo(cx, size);
  if (!isTJunctionEast) {
    ctx.moveTo(0, cy);
    ctx.lineTo(cx - roadV / 2, cy);
  }
  ctx.moveTo(cx + roadV / 2, cy);
  ctx.lineTo(size, cy);
  ctx.stroke();
  ctx.setLineDash([]);

  // علائم کنترل ترافیک بازوها (ایست، رعایت حق تقدم، خیابان اصلی)
  drawArmSigns(ctx, cx, cy, roadV, roadH, cfg);

  const isTrafficLight = q.scenarioType === 'traffic_light';
  const tlState = cfg.lightState || cfg.trafficLightState;
  if (isTrafficLight) {
    // خط‌کشی عابر پیاده و ریل راه‌آهن در صورت نیاز
    if (cfg.railway) {
      ctx.fillStyle = '#78350f';
      for (let rx = 10; rx < size; rx += 14) {
        ctx.fillRect(rx, cy - 12, 5, 24);
      }
      ctx.strokeStyle = '#cbd5e1';
      ctx.lineWidth = 2.5;
      ctx.beginPath();
      ctx.moveTo(0, cy - 8);
      ctx.lineTo(size, cy - 8);
      ctx.moveTo(0, cy + 8);
      ctx.lineTo(size, cy + 8);
      ctx.stroke();
    }
  }

  if (cfg.hasCrosswalk || cfg.pedestrian || cfg.pedestrians) {
    ctx.fillStyle = '#f8fafc';
    for (let sx = cx - roadV / 2 + 4; sx <= cx + roadV / 2 - 8; sx += 9) {
      ctx.fillRect(sx, cy + roadH / 2 + 2, 5, 11);
    }
  }

  if (isTrafficLight || tlState) {
    drawTrafficLightIndicator(ctx, cx + roadV / 2 + 15, cy + roadH / 2 + 12, tlState || 'red');
  }

  if (cfg.pedestrian || cfg.pedestrians) {
    const drawPed = (px, py) => {
      ctx.save();
      ctx.fillStyle = '#38bdf8';
      ctx.beginPath();
      ctx.roundRect(px - 5, py - 3, 10, 6, 3);
      ctx.fill();
      ctx.fillStyle = '#fde68a';
      ctx.beginPath();
      ctx.arc(px, py, 3, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#0f172a';
      ctx.lineWidth = 1;
      ctx.stroke();
      ctx.restore();
    };
    drawPed(cx - 10, cy + roadH / 2 + 7);
    if (cfg.pedestrians) drawPed(cx + 8, cy + roadH / 2 + 8);
  }

  if (cfg.policeOfficer) {
    const ox = cx + roadV / 2 - 4;
    const oy = cy + roadH / 2 - 4;
    ctx.save();
    ctx.fillStyle = '#1e3a8a';
    ctx.beginPath();
    ctx.roundRect(ox - 7, oy - 3.5, 14, 7, 3.5);
    ctx.fill();
    ctx.fillStyle = '#f8fafc';
    ctx.beginPath();
    ctx.arc(ox, oy, 4.2, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 1.1;
    ctx.stroke();
    ctx.restore();
  }

  const safeRightTurn =
    isTJunction && cfg.rightCarTurn === 'right'
      ? 'left'
      : isTJunctionEast && (!cfg.rightCarTurn || cfg.rightCarTurn === 'straight')
        ? 'right'
        : cfg.rightCarTurn || 'straight';
  const safeLeftTurn = isTJunction && cfg.leftCarTurn === 'left' ? 'right' : cfg.leftCarTurn || 'straight';
  const safeFrontTurn = isTJunctionEast && cfg.frontCarTurn === 'right' ? 'left' : cfg.frontCarTurn || 'straight';
  const safePlayerTurn =
    isTJunction && (!cfg.playerTurn || cfg.playerTurn === 'straight')
      ? 'right'
      : isTJunctionEast && cfg.playerTurn === 'left'
        ? 'straight'
        : cfg.playerTurn || 'straight';

  // خودروی سمت راست
  if (cfg.rightCar) {
    drawTopDownVehicle(ctx, cx + roadV / 2 + 34, cy - 13, -Math.PI / 2, {
      color: resolveVehicleColor(cfg.rightColor, cfg.rightType),
      type: cfg.rightType || 'car',
      turn: safeRightTurn,
    });
  } else if (isTrafficLight && (cfg.police || (cfg.ambulance && !cfg.rearEmergency))) {
    const rType = cfg.police ? 'police' : 'ambulance';
    drawTopDownVehicle(ctx, cx + roadV / 2 + 34, cy - 13, -Math.PI / 2, {
      color: '#f8fafc',
      type: rType,
      turn: 'straight',
    });
  } else if (isTrafficLight && cfg.bus) {
    drawTopDownVehicle(ctx, cx + roadV / 2 + 34, cy - 13, -Math.PI / 2, {
      color: '#facc15',
      type: 'bus',
      turn: 'straight',
    });
  }

  // خودروی سمت چپ
  if (cfg.leftCar && !isTJunctionEast) {
    drawTopDownVehicle(ctx, cx - roadV / 2 - 34, cy + 13, Math.PI / 2, {
      color: resolveVehicleColor(cfg.leftColor, cfg.leftType),
      type: cfg.leftType || 'car',
      turn: safeLeftTurn,
    });
  } else if (isTrafficLight && cfg.taxi) {
    drawTopDownVehicle(ctx, cx - roadV / 2 - 34, cy + 13, Math.PI / 2, {
      color: '#f59e0b',
      type: 'taxi',
      turn: 'straight',
    });
  }

  // خودروی روبرو
  if (cfg.frontCar && !isTJunction) {
    drawTopDownVehicle(ctx, cx - 13, cy - roadH / 2 - 34, Math.PI, {
      color: resolveVehicleColor(cfg.frontColor, cfg.frontType),
      type: cfg.frontType || 'car',
      turn: safeFrontTurn,
    });
  } else if (isTrafficLight && cfg.police && cfg.ambulance && !cfg.rearEmergency) {
    drawTopDownVehicle(ctx, cx - 13, cy - roadH / 2 - 34, Math.PI, {
      color: '#f8fafc',
      type: 'ambulance',
      turn: 'straight',
    });
  }

  if (isTrafficLight && cfg.crossCar && !cfg.rightCar && !cfg.leftCar) {
    drawTopDownVehicle(ctx, cx - 4, cy + 2, -Math.PI / 2, {
      color: '#2563eb',
      type: 'car',
      turn: 'straight',
    });
  }

  if (cfg.bicycle) {
    drawTopDownVehicle(ctx, cx + roadV / 2 - 7, cy + roadH / 2 + 30, 0, {
      color: '#06b6d4',
      type: 'bicycle',
      turn: 'straight',
    });
  }
  if (cfg.motorcycle && !cfg.frontCar && !cfg.rightCar && !cfg.leftCar) {
    drawTopDownVehicle(ctx, cx - 14, cy + roadH / 2 + 40, 0, {
      color: '#f97316',
      type: 'motorcycle',
      turn: 'straight',
    });
  }

  if (isTrafficLight && cfg.ambulance && cfg.rearEmergency) {
    drawTopDownVehicle(ctx, cx + 13, cy + roadH / 2 + 76, 0, {
      color: '#f8fafc',
      type: 'ambulance',
      turn: 'straight',
    });
  }

  // خودروی پایینی (شما یا خودروی رنگی سوال)
  const bottomCol =
    cfg.bottomColor || cfg.bottomType
      ? resolveVehicleColor(cfg.bottomColor, cfg.bottomType)
      : '#f1f5f9';
  const showPlayerBadge = !cfg.hidePlayerLabel;
  const playerY = isTrafficLight && cfg.ambulance && cfg.rearEmergency ? cy + roadH / 2 + 32 : cy + roadH / 2 + 38;
  drawTopDownVehicle(ctx, cx + 13, playerY, 0, {
    color: bottomCol,
    type: cfg.bottomType || 'car',
    isPlayer: showPlayerBadge,
    turn: safePlayerTurn,
    label: showPlayerBadge ? 'شما' : '',
  });

  return true;
}
