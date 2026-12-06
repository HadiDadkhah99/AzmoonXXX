const RED = '#d61f26';
const BLUE = '#1d4ed8';
const DARK = '#111827';
const WHITE = '#ffffff';
const AMBER = '#f59e0b';
const GREEN = '#16a34a';
const SLATE = '#64748b';

function drawWhiteSquareFrame(ctx, borderColor = DARK, fill = WHITE) {
  ctx.fillStyle = WHITE;
  ctx.fillRect(0, 0, 512, 512);
  ctx.fillStyle = fill;
  ctx.beginPath();
  ctx.roundRect(36, 36, 440, 440, 28);
  ctx.fill();
  ctx.lineWidth = 14;
  ctx.strokeStyle = borderColor;
  ctx.stroke();
}

function drawBlueRectFrame(ctx, bg = BLUE) {
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 512, 512);
  ctx.strokeStyle = WHITE;
  ctx.lineWidth = 16;
  ctx.strokeRect(24, 24, 464, 464);
}

function drawWidePlate(ctx, bg = WHITE, border = DARK, y = 128, h = 256) {
  ctx.fillStyle = '#f8fafc';
  ctx.fillRect(0, 0, 512, 512);
  ctx.fillStyle = bg;
  ctx.beginPath();
  ctx.roundRect(28, y, 456, h, 26);
  ctx.fill();
  ctx.lineWidth = 12;
  ctx.strokeStyle = border;
  ctx.stroke();
}

function drawTallPlate(ctx, bg = WHITE, border = DARK) {
  ctx.fillStyle = '#f8fafc';
  ctx.fillRect(0, 0, 512, 512);
  ctx.fillStyle = bg;
  ctx.beginPath();
  ctx.roundRect(146, 26, 220, 460, 22);
  ctx.fill();
  ctx.lineWidth = 10;
  ctx.strokeStyle = border;
  ctx.stroke();
}

function drawEndStripes(ctx) {
  ctx.save();
  ctx.strokeStyle = DARK;
  ctx.lineWidth = 16;
  for (let offset = -36; offset <= 36; offset += 18) {
    ctx.beginPath();
    ctx.moveTo(116 + offset, 396 + offset * 0.5);
    ctx.lineTo(396 + offset * 0.5, 116 + offset);
    ctx.stroke();
  }
  ctx.restore();
}

function drawRedRectSlash(ctx) {
  ctx.save();
  ctx.strokeStyle = RED;
  ctx.lineWidth = 34;
  ctx.beginPath();
  ctx.moveTo(64, 448);
  ctx.lineTo(448, 64);
  ctx.stroke();
  ctx.restore();
}

function drawTruckSilhouette(ctx, x, y, scale = 1, color = DARK, withTrailer = false) {
  ctx.save();
  ctx.translate(x, y);
  ctx.scale(scale, scale);
  ctx.fillStyle = color;
  if (withTrailer) {
    ctx.fillRect(-130, -56, 146, 76);
    ctx.fillRect(28, -42, 76, 62);
    ctx.fillStyle = WHITE;
    ctx.fillRect(58, -32, 34, 24);
    ctx.fillStyle = color;
    ctx.fillRect(16, -2, 16, 12);
    [-98, -56, -12, 48, 86].forEach((wx) => {
      ctx.beginPath();
      ctx.arc(wx, 28, 16, 0, Math.PI * 2);
      ctx.fill();
    });
  } else {
    ctx.fillRect(-100, -54, 120, 78);
    ctx.beginPath();
    ctx.moveTo(26, -40);
    ctx.lineTo(78, -40);
    ctx.lineTo(98, -8);
    ctx.lineTo(98, 24);
    ctx.lineTo(26, 24);
    ctx.closePath();
    ctx.fill();
    ctx.fillStyle = WHITE;
    ctx.fillRect(42, -30, 34, 22);
    ctx.fillStyle = color;
    [-64, 62].forEach((wx) => {
      ctx.beginPath();
      ctx.arc(wx, 34, 20, 0, Math.PI * 2);
      ctx.fill();
    });
  }
  ctx.restore();
}

function drawDeer(ctx, cx, cy) {
  ctx.save();
  ctx.translate(cx, cy);
  ctx.fillStyle = DARK;
  ctx.strokeStyle = DARK;
  ctx.lineCap = 'round';
  ctx.beginPath();
  ctx.ellipse(0, 10, 48, 20, -0.25, 0, Math.PI * 2);
  ctx.fill();
  ctx.lineWidth = 12;
  ctx.beginPath();
  ctx.moveTo(26, -2);
  ctx.lineTo(54, -44);
  ctx.lineTo(76, -42);
  // Antlers
  ctx.moveTo(52, -44);
  ctx.lineTo(42, -78);
  ctx.moveTo(46, -64);
  ctx.lineTo(62, -72);
  // Legs
  ctx.moveTo(30, 18);
  ctx.lineTo(66, 56);
  ctx.moveTo(20, 22);
  ctx.lineTo(36, 70);
  ctx.moveTo(-32, 22);
  ctx.lineTo(-70, 58);
  ctx.moveTo(-22, 26);
  ctx.lineTo(-42, 72);
  ctx.stroke();
  ctx.restore();
}

function drawChevronArrow(ctx, x, y, w, h, dir = 'right', color = RED) {
  const s = dir === 'right' ? 1 : -1;
  ctx.fillStyle = color;
  ctx.beginPath();
  ctx.moveTo(x - s * w * 0.5, y - h * 0.5);
  ctx.lineTo(x + s * w * 0.1, y - h * 0.5);
  ctx.lineTo(x + s * w * 0.5, y);
  ctx.lineTo(x + s * w * 0.1, y + h * 0.5);
  ctx.lineTo(x - s * w * 0.5, y + h * 0.5);
  ctx.lineTo(x - s * w * 0.1, y);
  ctx.closePath();
  ctx.fill();
}

export function drawExtraSign(ctx, signKey, h) {
  const {
    drawRedCircleFrame,
    drawBlueCircleFrame,
    drawTriangleFrame,
    drawSlash,
    drawArrow,
    drawMiniCar,
  } = h;

  switch (signKey) {
    // ---------------------------------------------------------
    // بازدارنده و انتظامی جدید
    // ---------------------------------------------------------
    case 'no_cars': {
      drawRedCircleFrame(ctx);
      drawMiniCar(ctx, 256, 262, 1.38, DARK);
      return true;
    }

    case 'no_trailers': {
      drawRedCircleFrame(ctx);
      drawTruckSilhouette(ctx, 256, 258, 1.05, DARK, true);
      drawSlash(ctx);
      return true;
    }

    case 'no_tractors': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.fillRect(198, 224, 114, 58);
      ctx.fillRect(178, 166, 68, 62);
      ctx.fillRect(284, 180, 16, 48);
      ctx.beginPath();
      ctx.arc(204, 308, 44, 0, Math.PI * 2);
      ctx.arc(318, 326, 26, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(204, 308, 18, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'no_handcarts': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.strokeStyle = DARK;
      ctx.lineCap = 'round';
      // Person pushing handcart (matching official Iranian chart)
      ctx.beginPath();
      ctx.arc(328, 178, 18, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 18;
      ctx.beginPath();
      ctx.moveTo(324, 200);
      ctx.lineTo(318, 268);
      ctx.moveTo(318, 268);
      ctx.lineTo(298, 344);
      ctx.moveTo(318, 268);
      ctx.lineTo(350, 344);
      ctx.moveTo(322, 214);
      ctx.lineTo(266, 250);
      ctx.stroke();
      // Wheelbarrow/handcart
      ctx.lineWidth = 12;
      ctx.beginPath();
      ctx.moveTo(154, 248);
      ctx.lineTo(256, 256);
      ctx.lineTo(234, 294);
      ctx.lineTo(176, 294);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(246, 260);
      ctx.lineTo(278, 246);
      ctx.moveTo(232, 294);
      ctx.lineTo(244, 336);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(178, 316, 24, 0, Math.PI * 2);
      ctx.stroke();
      return true;
    }

    case 'no_hazmat': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = '#ea580c';
      ctx.beginPath();
      ctx.roundRect(184, 134, 144, 134, 14);
      ctx.fill();
      ctx.lineWidth = 10;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.fillRect(168, 282, 176, 24);
      ctx.beginPath();
      ctx.arc(204, 326, 20, 0, Math.PI * 2);
      ctx.arc(308, 326, 20, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'max_width_2m': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(86, 226);
      ctx.lineTo(86, 286);
      ctx.lineTo(134, 256);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(426, 226);
      ctx.lineTo(426, 286);
      ctx.lineTo(378, 256);
      ctx.closePath();
      ctx.fill();
      ctx.font = 'bold 132px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۲m', 256, 262);
      return true;
    }

    case 'max_length_10m': {
      drawRedCircleFrame(ctx);
      drawTruckSilhouette(ctx, 256, 214, 0.92, DARK, false);
      drawArrow(ctx, 184, 334, 114, 334, 16, 32, DARK);
      drawArrow(ctx, 328, 334, 398, 334, 16, 32, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 64px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('10m', 256, 336);
      return true;
    }

    case 'max_axle_weight_2t': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.fillRect(156, 318, 200, 18);
      ctx.beginPath();
      ctx.arc(166, 327, 30, 0, Math.PI * 2);
      ctx.arc(346, 327, 30, 0, Math.PI * 2);
      ctx.fill();
      drawArrow(ctx, 256, 226, 256, 300, 16, 34, DARK);
      ctx.font = 'bold 104px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('2t', 256, 164);
      return true;
    }

    case 'min_distance_70m': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 88px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('70m', 256, 174);
      // Two side-profile cars following
      for (const [cx, flip] of [[156, 1], [356, -1]]) {
        ctx.save();
        ctx.translate(cx, 312);
        ctx.scale(flip, 1);
        ctx.fillStyle = DARK;
        ctx.beginPath();
        ctx.roundRect(-52, -14, 96, 30, 6);
        ctx.fill();
        ctx.beginPath();
        ctx.moveTo(-36, -14);
        ctx.lineTo(-18, -38);
        ctx.lineTo(18, -38);
        ctx.lineTo(32, -14);
        ctx.closePath();
        ctx.fill();
        ctx.beginPath();
        ctx.arc(-26, 20, 14, 0, Math.PI * 2);
        ctx.arc(22, 20, 14, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }
      return true;
    }

    case 'no_parking_odd': {
      drawBlueCircleFrame(ctx);
      ctx.beginPath();
      ctx.arc(256, 256, 216, 0, Math.PI * 2);
      ctx.lineWidth = 44;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.fillRect(236, 158, 40, 196);
      drawSlash(ctx, RED);
      return true;
    }

    case 'no_parking_even': {
      drawBlueCircleFrame(ctx);
      ctx.beginPath();
      ctx.arc(256, 256, 216, 0, Math.PI * 2);
      ctx.lineWidth = 44;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.fillRect(198, 158, 34, 196);
      ctx.fillRect(280, 158, 34, 196);
      drawSlash(ctx, RED);
      return true;
    }

    case 'speed_80': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 190px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۸۰', 256, 270);
      return true;
    }

    case 'end_speed_60': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      ctx.beginPath();
      ctx.arc(256, 256, 236, 0, Math.PI * 2);
      ctx.lineWidth = 14;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      ctx.fillStyle = SLATE;
      ctx.font = 'bold 184px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۶۰', 256, 268);
      drawEndStripes(ctx);
      return true;
    }

    case 'end_no_truck_overtaking': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      ctx.beginPath();
      ctx.arc(256, 256, 236, 0, Math.PI * 2);
      ctx.lineWidth = 14;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      drawTruckSilhouette(ctx, 186, 256, 0.56, SLATE, false);
      drawMiniCar(ctx, 336, 260, 0.85, '#475569');
      drawEndStripes(ctx);
      return true;
    }

    case 'customs_stop': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(112, 234, 288, 44, 22);
      ctx.fill();
      ctx.font = 'bold 74px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('ایست', 256, 174);
      ctx.font = 'bold 64px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('بازرسی', 256, 342);
      return true;
    }

    case 'give_way_oncoming': {
      drawRedCircleFrame(ctx);
      drawArrow(ctx, 188, 144, 188, 368, 30, 56, DARK);
      drawArrow(ctx, 324, 368, 324, 144, 30, 56, RED);
      return true;
    }

    case 'end_priority_road': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      ctx.save();
      ctx.translate(256, 256);
      ctx.rotate(Math.PI / 4);
      ctx.fillStyle = AMBER;
      ctx.fillRect(-130, -130, 260, 260);
      ctx.lineWidth = 22;
      ctx.strokeStyle = DARK;
      ctx.strokeRect(-162, -162, 324, 324);
      ctx.restore();
      drawEndStripes(ctx);
      return true;
    }

    // ---------------------------------------------------------
    // دستوری (آبی دایره‌ای / مربعی)
    // ---------------------------------------------------------
    case 'mandatory_turn_right': {
      drawBlueCircleFrame(ctx);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 38;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(192, 368);
      ctx.lineTo(192, 224);
      ctx.quadraticCurveTo(192, 182, 240, 182);
      ctx.lineTo(334, 182);
      ctx.stroke();
      drawArrow(ctx, 290, 182, 376, 182, 38, 68, WHITE);
      return true;
    }

    case 'mandatory_turn_left': {
      drawBlueCircleFrame(ctx);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 38;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(320, 368);
      ctx.lineTo(320, 224);
      ctx.quadraticCurveTo(320, 182, 272, 182);
      ctx.lineTo(178, 182);
      ctx.stroke();
      drawArrow(ctx, 222, 182, 136, 182, 38, 68, WHITE);
      return true;
    }

    case 'mandatory_straight_left': {
      drawBlueCircleFrame(ctx);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 34;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(300, 392);
      ctx.lineTo(300, 148);
      ctx.moveTo(300, 290);
      ctx.quadraticCurveTo(300, 240, 246, 240);
      ctx.lineTo(178, 240);
      ctx.stroke();
      drawArrow(ctx, 300, 200, 300, 112, 34, 60, WHITE);
      drawArrow(ctx, 226, 240, 136, 240, 34, 60, WHITE);
      return true;
    }

    case 'mandatory_either_side': {
      drawBlueCircleFrame(ctx);
      drawArrow(ctx, 256, 146, 144, 346, 36, 64, WHITE);
      drawArrow(ctx, 256, 146, 368, 346, 36, 64, WHITE);
      return true;
    }

    case 'pedestrian_lane': {
      drawBlueCircleFrame(ctx);
      // Adult + child holding hands (matching official Iranian chart)
      ctx.fillStyle = WHITE;
      ctx.strokeStyle = WHITE;
      ctx.lineCap = 'round';
      // Adult
      ctx.beginPath();
      ctx.arc(216, 134, 22, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 24;
      ctx.beginPath();
      ctx.moveTo(216, 162);
      ctx.lineTo(216, 272);
      ctx.moveTo(216, 184);
      ctx.lineTo(176, 244);
      ctx.moveTo(216, 188);
      ctx.lineTo(266, 242);
      ctx.moveTo(216, 272);
      ctx.lineTo(188, 374);
      ctx.moveTo(216, 272);
      ctx.lineTo(246, 374);
      ctx.stroke();
      // Child
      ctx.beginPath();
      ctx.arc(308, 224, 16, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 18;
      ctx.beginPath();
      ctx.moveTo(308, 244);
      ctx.lineTo(308, 314);
      ctx.moveTo(308, 260);
      ctx.lineTo(266, 242);
      ctx.moveTo(308, 260);
      ctx.lineTo(342, 294);
      ctx.moveTo(308, 314);
      ctx.lineTo(286, 374);
      ctx.moveTo(308, 314);
      ctx.lineTo(330, 374);
      ctx.stroke();
      return true;
    }

    case 'bus_lane': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.roundRect(168, 128, 176, 228, 28);
      ctx.fill();
      ctx.fillStyle = BLUE;
      ctx.fillRect(190, 154, 132, 86);
      ctx.beginPath();
      ctx.arc(204, 304, 18, 0, Math.PI * 2);
      ctx.arc(308, 304, 18, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(184, 354, 32, 30);
      ctx.fillRect(296, 354, 32, 30);
      return true;
    }

    case 'snow_chains_mandatory': {
      drawBlueCircleFrame(ctx);
      // Tall chained tire ellipse matching official Iranian sign
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.ellipse(256, 256, 78, 142, 0, 0, Math.PI * 2);
      ctx.stroke();
      ctx.lineWidth = 10;
      ctx.beginPath();
      ctx.ellipse(256, 256, 44, 102, 0, 0, Math.PI * 2);
      ctx.stroke();
      // Chain links across tire tread
      ctx.lineWidth = 8;
      for (let i = -3; i <= 3; i++) {
        const y = 256 + i * 34;
        ctx.beginPath();
        ctx.moveTo(192, y - 10);
        ctx.lineTo(320, y + 10);
        ctx.moveTo(192, y + 10);
        ctx.lineTo(320, y - 10);
        ctx.stroke();
      }
      return true;
    }

    case 'priority_over_oncoming': {
      drawBlueRectFrame(ctx, BLUE);
      drawArrow(ctx, 182, 138, 182, 374, 28, 52, RED);
      drawArrow(ctx, 324, 384, 324, 128, 40, 74, WHITE);
      return true;
    }

    // ---------------------------------------------------------
    // اخطاری جدید (از اسکرین‌شات ۵ و ۱)
    // ---------------------------------------------------------
    case 'warn_curve_left': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 30;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(300, 392);
      ctx.lineTo(300, 280);
      ctx.lineTo(206, 224);
      ctx.stroke();
      drawArrow(ctx, 256, 254, 188, 214, 26, 46, DARK);
      return true;
    }

    case 'warn_double_curve_left': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 28;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(288, 396);
      ctx.lineTo(288, 342);
      ctx.lineTo(218, 296);
      ctx.lineTo(288, 244);
      ctx.lineTo(252, 192);
      ctx.stroke();
      drawArrow(ctx, 280, 230, 242, 174, 26, 46, DARK);
      return true;
    }

    case 'warn_narrow_right': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 24;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(192, 392);
      ctx.lineTo(192, 196);
      ctx.moveTo(336, 392);
      ctx.lineTo(336, 310);
      ctx.lineTo(288, 260);
      ctx.lineTo(288, 196);
      ctx.stroke();
      return true;
    }

    case 'warn_narrow_left': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 24;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(320, 392);
      ctx.lineTo(320, 196);
      ctx.moveTo(176, 392);
      ctx.lineTo(176, 310);
      ctx.lineTo(224, 260);
      ctx.lineTo(224, 196);
      ctx.stroke();
      return true;
    }

    case 'warn_dip': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(136, 340, 240, 18);
      ctx.beginPath();
      ctx.arc(256, 340, 56, 0, Math.PI, false);
      ctx.fill();
      return true;
    }

    case 'warn_hump': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(136, 356, 240, 20);
      ctx.beginPath();
      ctx.arc(256, 356, 68, Math.PI, 0);
      ctx.fill();
      return true;
    }

    case 'warn_quayside': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(130, 344, 126, 48);
      ctx.save();
      ctx.translate(286, 290);
      ctx.rotate(0.45);
      drawMiniCar(ctx, 0, 0, 0.56, DARK);
      ctx.restore();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 10;
      for (const wy of [372, 394]) {
        ctx.beginPath();
        ctx.moveTo(256, wy);
        ctx.quadraticCurveTo(286, wy - 12, 316, wy);
        ctx.quadraticCurveTo(346, wy + 12, 376, wy);
        ctx.stroke();
      }
      return true;
    }

    case 'warn_drawbridge': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(128, 344, 86, 24);
      ctx.fillRect(304, 344, 78, 24);
      ctx.lineWidth = 18;
      ctx.strokeStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(214, 354);
      ctx.lineTo(312, 260);
      ctx.stroke();
      ctx.lineWidth = 8;
      for (const wy of [380, 398]) {
        ctx.beginPath();
        ctx.moveTo(132, wy);
        for (let wx = 132; wx < 368; wx += 48) {
          ctx.quadraticCurveTo(wx + 12, wy - 10, wx + 24, wy);
          ctx.quadraticCurveTo(wx + 36, wy + 10, wx + 48, wy);
        }
        ctx.stroke();
      }
      return true;
    }

    case 'warn_soft_shoulder': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(136, 362, 162, 24);
      ctx.save();
      ctx.translate(284, 310);
      ctx.rotate(0.32);
      drawMiniCar(ctx, 0, 0, 0.65, DARK);
      ctx.restore();
      return true;
    }

    case 'warn_wild_animals': {
      drawTriangleFrame(ctx, false);
      drawDeer(ctx, 256, 314);
      return true;
    }

    case 'warn_side_road_left': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 196, 40, 196);
      ctx.fillRect(154, 276, 84, 32);
      return true;
    }

    case 'warn_t_junction': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 260, 40, 132);
      ctx.fillRect(160, 260, 192, 36);
      return true;
    }

    case 'warn_y_junction': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 34;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 392);
      ctx.lineTo(256, 294);
      ctx.lineTo(192, 218);
      ctx.moveTo(256, 294);
      ctx.lineTo(320, 218);
      ctx.stroke();
      return true;
    }

    case 'warn_merge_right': {
      drawTriangleFrame(ctx, false);
      drawArrow(ctx, 222, 392, 222, 184, 38, 68, DARK);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 26;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(320, 368);
      ctx.lineTo(228, 276);
      ctx.stroke();
      return true;
    }

    case 'warn_merge_left': {
      drawTriangleFrame(ctx, false);
      drawArrow(ctx, 290, 392, 290, 184, 38, 68, DARK);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 26;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(192, 368);
      ctx.lineTo(284, 276);
      ctx.stroke();
      return true;
    }

    case 'warn_staggered_junction': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 196, 40, 196);
      ctx.fillRect(276, 246, 72, 30);
      ctx.fillRect(164, 316, 72, 30);
      return true;
    }

    case 'warn_stop_ahead': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      const octR = 64;
      for (let i = 0; i < 8; i++) {
        const a = (Math.PI / 8) + (i * Math.PI) / 4;
        const x = 256 + Math.cos(a) * octR;
        const y = 314 + Math.sin(a) * octR;
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
      ctx.closePath();
      ctx.fill();
      return true;
    }

    case 'warn_yield_ahead': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 18;
      ctx.beginPath();
      ctx.moveTo(194, 272);
      ctx.lineTo(318, 272);
      ctx.lineTo(256, 374);
      ctx.closePath();
      ctx.stroke();
      return true;
    }

    case 'warn_traffic_jam': {
      drawTriangleFrame(ctx, false);
      drawMiniCar(ctx, 214, 250, 0.56, DARK);
      drawMiniCar(ctx, 254, 298, 0.56, DARK);
      drawMiniCar(ctx, 294, 346, 0.56, DARK);
      return true;
    }

    case 'warn_danger': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(238, 176, 36, 148, 16);
      ctx.fill();
      ctx.beginPath();
      ctx.arc(256, 366, 22, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'warn_railway_cross_single': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      ctx.strokeStyle = RED;
      ctx.lineWidth = 72;
      ctx.lineCap = 'butt';
      ctx.beginPath();
      ctx.moveTo(74, 108);
      ctx.lineTo(438, 404);
      ctx.moveTo(438, 108);
      ctx.lineTo(74, 404);
      ctx.stroke();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 42;
      ctx.beginPath();
      ctx.moveTo(82, 114);
      ctx.lineTo(430, 398);
      ctx.moveTo(430, 114);
      ctx.lineTo(82, 398);
      ctx.stroke();
      return true;
    }

    case 'warn_railway_cross_double': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      [0, -78].forEach((dy) => {
        ctx.strokeStyle = RED;
        ctx.lineWidth = 50;
        ctx.beginPath();
        ctx.moveTo(76, 170 + dy);
        ctx.lineTo(436, 420 + dy);
        ctx.moveTo(436, 170 + dy);
        ctx.lineTo(76, 420 + dy);
        ctx.stroke();
        ctx.strokeStyle = WHITE;
        ctx.lineWidth = 26;
        ctx.beginPath();
        ctx.moveTo(86, 176 + dy);
        ctx.lineTo(426, 414 + dy);
        ctx.moveTo(426, 176 + dy);
        ctx.lineTo(86, 414 + dy);
        ctx.stroke();
      });
      return true;
    }

    case 'warn_tramway': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(212, 232, 88, 126, 14);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(228, 250, 56, 42);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 10;
      ctx.beginPath();
      ctx.moveTo(256, 232);
      ctx.lineTo(232, 200);
      ctx.lineTo(280, 200);
      ctx.closePath();
      ctx.moveTo(192, 386);
      ctx.lineTo(320, 386);
      ctx.stroke();
      return true;
    }

    case 'warn_rail_300m':
    case 'warn_rail_200m':
    case 'warn_rail_100m': {
      drawTallPlate(ctx, WHITE, SLATE);
      const count = signKey === 'warn_rail_300m' ? 3 : signKey === 'warn_rail_200m' ? 2 : 1;
      ctx.fillStyle = RED;
      for (let i = 0; i < count; i++) {
        const y0 = 110 + i * 102;
        ctx.beginPath();
        ctx.moveTo(156, y0);
        ctx.lineTo(356, y0 + 52);
        ctx.lineTo(356, y0 + 92);
        ctx.lineTo(156, y0 + 40);
        ctx.closePath();
        ctx.fill();
      }
      return true;
    }

    case 'warn_low_aircraft': {
      drawTriangleFrame(ctx, false);
      ctx.save();
      ctx.translate(256, 294);
      ctx.rotate(-0.45);
      ctx.fillStyle = DARK;
      ctx.fillRect(-72, -12, 144, 24);
      ctx.beginPath();
      ctx.moveTo(-10, -12);
      ctx.lineTo(-42, -84);
      ctx.lineTo(18, -12);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(-10, 12);
      ctx.lineTo(-42, 84);
      ctx.lineTo(18, 12);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(-64, -12);
      ctx.lineTo(-82, -44);
      ctx.lineTo(-46, -12);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
      return true;
    }

    case 'chevron_right_single': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      drawChevronArrow(ctx, 256, 256, 220, 310, 'right', RED);
      return true;
    }

    case 'chevron_left_single': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      drawChevronArrow(ctx, 256, 256, 220, 310, 'left', RED);
      return true;
    }

    case 'chevron_right_group': {
      drawWidePlate(ctx, WHITE, '#cbd5e1', 148, 216);
      drawChevronArrow(ctx, 134, 256, 118, 168, 'right', RED);
      drawChevronArrow(ctx, 256, 256, 118, 168, 'right', RED);
      drawChevronArrow(ctx, 378, 256, 118, 168, 'right', RED);
      return true;
    }

    case 'chevron_left_group': {
      drawWidePlate(ctx, WHITE, '#cbd5e1', 148, 216);
      drawChevronArrow(ctx, 134, 256, 118, 168, 'left', RED);
      drawChevronArrow(ctx, 256, 256, 118, 168, 'left', RED);
      drawChevronArrow(ctx, 378, 256, 118, 168, 'left', RED);
      return true;
    }

    case 'hazard_marker_right':
    case 'hazard_marker_left': {
      drawTallPlate(ctx, WHITE, SLATE);
      ctx.save();
      ctx.beginPath();
      ctx.roundRect(152, 32, 208, 448, 18);
      ctx.clip();
      ctx.fillStyle = RED;
      const dir = signKey === 'hazard_marker_right' ? -1 : 1;
      for (let y = -120; y < 600; y += 116) {
        ctx.beginPath();
        ctx.moveTo(130, y);
        ctx.lineTo(382, y + dir * 96);
        ctx.lineTo(382, y + dir * 96 + 58);
        ctx.lineTo(130, y + 58);
        ctx.closePath();
        ctx.fill();
      }
      ctx.restore();
      return true;
    }

    case 'hazard_marker_two_way': {
      drawTallPlate(ctx, WHITE, SLATE);
      ctx.save();
      ctx.beginPath();
      ctx.roundRect(152, 32, 208, 448, 18);
      ctx.clip();
      ctx.fillStyle = RED;
      for (let y = 74; y < 520; y += 112) {
        ctx.beginPath();
        ctx.moveTo(146, y + 62);
        ctx.lineTo(256, y - 34);
        ctx.lineTo(366, y + 62);
        ctx.lineTo(366, y + 114);
        ctx.lineTo(256, y + 18);
        ctx.lineTo(146, y + 114);
        ctx.closePath();
        ctx.fill();
      }
      ctx.restore();
      return true;
    }

    // ---------------------------------------------------------
    // اخباری جدید (از اسکرین‌شات ۳ و ۱)
    // ---------------------------------------------------------
    case 'highway_end': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.moveTo(116, 412);
      ctx.lineTo(192, 112);
      ctx.lineTo(240, 112);
      ctx.lineTo(222, 412);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(396, 412);
      ctx.lineTo(320, 112);
      ctx.lineTo(272, 112);
      ctx.lineTo(290, 412);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = BLUE;
      ctx.fillRect(88, 214, 336, 48);
      ctx.fillStyle = WHITE;
      ctx.fillRect(98, 224, 316, 26);
      ctx.fillRect(114, 250, 26, 28);
      ctx.fillRect(372, 250, 26, 28);
      drawRedRectSlash(ctx);
      return true;
    }

    case 'city_entry':
    case 'city_exit': {
      drawWidePlate(ctx, BLUE, WHITE, 128, 256);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 8;
      ctx.beginPath();
      ctx.roundRect(42, 142, 428, 228, 18);
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.font = 'bold 92px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('مشهد', 256, 218);
      ctx.font = 'bold 50px Arial, sans-serif';
      ctx.fillText('Mashhad', 256, 312);
      if (signKey === 'city_exit') {
        drawRedRectSlash(ctx);
      }
      return true;
    }

    case 'residential_start':
    case 'residential_end': {
      drawWidePlate(ctx, WHITE, DARK, 134, 244);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(46, 362);
      ctx.lineTo(46, 268);
      ctx.lineTo(86, 242);
      ctx.lineTo(118, 268);
      ctx.lineTo(136, 268);
      ctx.lineTo(156, 152);
      ctx.lineTo(176, 268);
      ctx.lineTo(206, 268);
      ctx.lineTo(206, 238);
      ctx.lineTo(250, 238);
      ctx.lineTo(250, 294);
      ctx.lineTo(294, 294);
      ctx.lineTo(294, 252);
      ctx.lineTo(352, 252);
      ctx.lineTo(352, 282);
      ctx.lineTo(392, 282);
      ctx.lineTo(392, 228);
      ctx.lineTo(466, 228);
      ctx.lineTo(466, 362);
      ctx.closePath();
      ctx.fill();
      if (signKey === 'residential_end') {
        drawRedRectSlash(ctx);
      }
      return true;
    }

    case 'speed_zone_30':
    case 'speed_zone_30_end': {
      drawTallPlate(ctx, WHITE, DARK);
      const isEnd = signKey === 'speed_zone_30_end';
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.beginPath();
      ctx.arc(256, 258, 86, 0, Math.PI * 2);
      ctx.fillStyle = WHITE;
      ctx.fill();
      ctx.lineWidth = 20;
      ctx.strokeStyle = isEnd ? DARK : RED;
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.font = 'bold 80px Arial, sans-serif';
      ctx.textBaseline = 'middle';
      ctx.fillText('30', 256, 262);
      if (isEnd) {
        ctx.save();
        ctx.beginPath();
        ctx.roundRect(150, 30, 212, 452, 20);
        ctx.clip();
        ctx.strokeStyle = DARK;
        ctx.lineWidth = 10;
        for (let off = -24; off <= 24; off += 12) {
          ctx.beginPath();
          ctx.moveTo(154 + off, 434 + off * 0.45);
          ctx.lineTo(358 + off * 0.45, 92 + off);
          ctx.stroke();
        }
        ctx.restore();
      }
      return true;
    }

    case 'no_parking_zone': {
      drawTallPlate(ctx, WHITE, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.beginPath();
      ctx.arc(256, 264, 86, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.lineWidth = 24;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(196, 204);
      ctx.lineTo(316, 324);
      ctx.stroke();
      return true;
    }

    case 'no_parking_zone_end': {
      drawTallPlate(ctx, WHITE, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.beginPath();
      ctx.arc(256, 264, 86, 0, Math.PI * 2);
      ctx.fillStyle = '#94a3b8';
      ctx.fill();
      ctx.lineWidth = 22;
      ctx.strokeStyle = SLATE;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(196, 204);
      ctx.lineTo(316, 324);
      ctx.stroke();
      ctx.save();
      ctx.beginPath();
      ctx.roundRect(150, 30, 212, 452, 20);
      ctx.clip();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 10;
      for (let off = -24; off <= 24; off += 12) {
        ctx.beginPath();
        ctx.moveTo(154 + off, 434 + off * 0.45);
        ctx.lineTo(358 + off * 0.45, 92 + off);
        ctx.stroke();
      }
      ctx.restore();
      return true;
    }

    case 'free_parking_zone': {
      drawTallPlate(ctx, WHITE, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.fillStyle = BLUE;
      ctx.beginPath();
      ctx.roundRect(176, 176, 160, 168, 16);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 122px Arial, sans-serif';
      ctx.textBaseline = 'middle';
      ctx.fillText('P', 256, 264);
      return true;
    }

    case 'tunnel_info':
    case 'tunnel_end_info': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(184, 92, 144, 154);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(202, 246);
      ctx.lineTo(202, 164);
      ctx.arc(256, 164, 54, Math.PI, 0, false);
      ctx.lineTo(310, 246);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(250, 186, 12, 60);
      if (signKey === 'tunnel_end_info') {
        ctx.strokeStyle = RED;
        ctx.lineWidth = 28;
        ctx.beginPath();
        ctx.moveTo(154, 464);
        ctx.lineTo(358, 48);
        ctx.stroke();
      }
      return true;
    }

    case 'park_and_ride': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.roundRect(86, 126, 340, 260, 34);
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.fillRect(114, 168, 284, 176);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 124px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('P+R', 256, 262);
      return true;
    }

    case 'disabled_parking': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 148px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('P', 216, 126);
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.roundRect(172, 232, 168, 176, 12);
      ctx.fill();
      // Black wheelchair symbol inside white box
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.arc(244, 272, 14, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 14;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.arc(240, 352, 34, -0.35, Math.PI + 0.65, false);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(242, 290);
      ctx.lineTo(242, 340);
      ctx.lineTo(286, 340);
      ctx.lineTo(300, 378);
      ctx.stroke();
      return true;
    }

    case 'bus_stop_info': {
      drawTallPlate(ctx, '#fde047', DARK);
      // Mini no-stopping badge top left
      ctx.beginPath();
      ctx.arc(192, 74, 26, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.lineWidth = 8;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(174, 56);
      ctx.lineTo(210, 92);
      ctx.moveTo(210, 56);
      ctx.lineTo(174, 92);
      ctx.stroke();
      // Black side bus top right
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 54, 96, 38);
      ctx.fillStyle = '#fde047';
      for (let wx = 242; wx <= 304; wx += 22) {
        ctx.fillRect(wx, 60, 16, 14);
      }
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.arc(254, 96, 8, 0, Math.PI * 2);
      ctx.arc(314, 96, 8, 0, Math.PI * 2);
      ctx.fill();
      ctx.font = 'bold 34px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('ایستگاه اتوبوس', 256, 164);
      ctx.font = 'bold 28px Arial, sans-serif';
      ctx.fillText('Bus Stop', 256, 226);
      ctx.font = 'bold 26px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'right';
      ctx.fillText('خط:', 336, 296);
      return true;
    }

    case 'metro_stop_info': {
      drawTallPlate(ctx, '#fde047', DARK);
      ctx.beginPath();
      ctx.arc(192, 74, 26, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.lineWidth = 8;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(174, 56);
      ctx.lineTo(210, 92);
      ctx.moveTo(210, 56);
      ctx.lineTo(174, 92);
      ctx.stroke();
      // Black tram silhouette top right
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 56, 98, 34);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 5;
      ctx.beginPath();
      ctx.moveTo(266, 56);
      ctx.lineTo(284, 38);
      ctx.lineTo(302, 56);
      ctx.stroke();
      ctx.fillStyle = '#fde047';
      for (let wx = 244; wx <= 306; wx += 22) {
        ctx.fillRect(wx, 62, 16, 14);
      }
      ctx.fillStyle = DARK;
      ctx.font = 'bold 30px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('ایستگاه قطار شهری', 256, 164);
      ctx.font = 'bold 28px Arial, sans-serif';
      ctx.fillText('Train Stop', 256, 226);
      ctx.font = 'bold 26px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'right';
      ctx.fillText('خط:', 336, 296);
      return true;
    }

    case 'telephone_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(88, 88, 336, 336);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 36;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.arc(308, 256, 114, Math.PI * 0.68, Math.PI * 1.32);
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(230, 134, 46, 56, 12);
      ctx.roundRect(230, 322, 46, 56, 12);
      ctx.fill();
      return true;
    }

    case 'repair_shop_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(88, 88, 336, 336);
      ctx.fillStyle = DARK;
      ctx.fillRect(236, 190, 40, 174);
      ctx.beginPath();
      ctx.arc(256, 176, 46, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(236, 126, 40, 46);
      ctx.fillStyle = DARK;
      ctx.fillRect(216, 354, 80, 22);
      return true;
    }

    case 'first_aid_info': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(176, 136, 160, 184);
      ctx.fillStyle = RED;
      ctx.beginPath();
      ctx.arc(266, 228, 62, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(236, 228, 52, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'restaurant_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      // Fork (bottom-left to top-right)
      ctx.beginPath();
      ctx.moveTo(164, 360);
      ctx.lineTo(318, 194);
      ctx.stroke();
      ctx.lineWidth = 10;
      for (const off of [-14, 0, 14]) {
        ctx.beginPath();
        ctx.moveTo(314 + off * 0.7, 198 + off * 0.7);
        ctx.lineTo(348 + off * 0.7, 160 + off * 0.7);
        ctx.stroke();
      }
      // Knife (bottom-right to top-left)
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(348, 360);
      ctx.lineTo(176, 164);
      ctx.stroke();
      return true;
    }

    case 'cafe_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(172, 186, 148, 124, [0, 0, 56, 56]);
      ctx.fill();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 18;
      ctx.beginPath();
      ctx.arc(320, 240, 28, -Math.PI / 2, Math.PI / 2);
      ctx.stroke();
      ctx.fillRect(146, 326, 210, 20);
      return true;
    }

    case 'hotel_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      ctx.fillStyle = DARK;
      ctx.fillRect(128, 286, 256, 30);
      ctx.fillRect(128, 224, 22, 130);
      ctx.fillRect(362, 266, 22, 88);
      ctx.beginPath();
      ctx.arc(178, 256, 24, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillRect(212, 244, 146, 34);
      return true;
    }

    case 'camping_info': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(176, 86, 160, 160);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(256, 112);
      ctx.lineTo(318, 224);
      ctx.lineTo(194, 224);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.moveTo(256, 162);
      ctx.lineTo(280, 224);
      ctx.lineTo(232, 224);
      ctx.closePath();
      ctx.fill();
      return true;
    }

    case 'caravan_info': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(176, 152, 160, 174);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(194, 198, 114, 62, 12);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(214, 212, 42, 26);
      ctx.fillStyle = DARK;
      ctx.fillRect(304, 252, 22, 8);
      ctx.beginPath();
      ctx.arc(246, 266, 14, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'guesthouse_info': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      // House on right
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(298, 164);
      ctx.lineTo(392, 246);
      ctx.lineTo(372, 246);
      ctx.lineTo(372, 362);
      ctx.lineTo(224, 362);
      ctx.lineTo(224, 246);
      ctx.lineTo(204, 246);
      ctx.closePath();
      ctx.fill();
      // Tree on left
      ctx.beginPath();
      ctx.moveTo(164, 176);
      ctx.lineTo(204, 302);
      ctx.lineTo(124, 302);
      ctx.closePath();
      ctx.fill();
      ctx.fillRect(156, 302, 16, 60);
      return true;
    }

    case 'picnic_info': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(176, 114, 160, 216);
      // Tiered pine tree
      ctx.fillStyle = DARK;
      for (const [ty, bw] of [[134, 34], [168, 46], [204, 56]]) {
        ctx.beginPath();
        ctx.moveTo(274, ty);
        ctx.lineTo(274 + bw, ty + 48);
        ctx.lineTo(274 - bw, ty + 48);
        ctx.closePath();
        ctx.fill();
      }
      ctx.fillRect(266, 252, 16, 48);
      // Picnic bench on left
      ctx.fillRect(188, 258, 44, 10);
      ctx.fillRect(194, 268, 8, 32);
      ctx.fillRect(218, 268, 8, 32);
      return true;
    }

    case 'wc_info': {
      drawWhiteSquareFrame(ctx, BLUE, WHITE);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 170px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('WC', 256, 266);
      return true;
    }

    case 'pedestrian_zone_start': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(210, 176, 22, 0, Math.PI * 2);
      ctx.arc(306, 206, 18, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(210, 202);
      ctx.lineTo(210, 286);
      ctx.lineTo(186, 366);
      ctx.moveTo(210, 286);
      ctx.lineTo(234, 366);
      ctx.moveTo(306, 228);
      ctx.lineTo(306, 296);
      ctx.lineTo(286, 366);
      ctx.moveTo(306, 296);
      ctx.lineTo(326, 366);
      ctx.stroke();
      return true;
    }

    case 'underpass_overpass': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(106, 386);
      ctx.lineTo(164, 386);
      ctx.lineTo(164, 340);
      ctx.lineTo(220, 340);
      ctx.lineTo(220, 294);
      ctx.lineTo(276, 294);
      ctx.lineTo(276, 248);
      ctx.lineTo(332, 248);
      ctx.lineTo(332, 202);
      ctx.lineTo(400, 202);
      ctx.stroke();
      // Walking figure climbing stairs
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(254, 118, 20, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 18;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(254, 142);
      ctx.lineTo(246, 206);
      ctx.lineTo(214, 266);
      ctx.moveTo(246, 206);
      ctx.lineTo(282, 250);
      ctx.moveTo(250, 160);
      ctx.lineTo(292, 184);
      ctx.moveTo(250, 160);
      ctx.lineTo(214, 196);
      ctx.stroke();
      return true;
    }

    case 'dead_end_right': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(204, 82, 46, 348);
      ctx.fillRect(250, 232, 68, 46);
      ctx.fillStyle = RED;
      ctx.fillRect(306, 202, 40, 106);
      return true;
    }

    case 'lane_increase': {
      drawWidePlate(ctx, WHITE, DARK, 116, 280);
      drawArrow(ctx, 134, 366, 134, 152, 22, 42, DARK);
      drawArrow(ctx, 242, 366, 242, 152, 22, 42, DARK);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(396, 366);
      ctx.lineTo(396, 296);
      ctx.lineTo(352, 234);
      ctx.lineTo(352, 182);
      ctx.stroke();
      drawArrow(ctx, 352, 224, 352, 152, 22, 42, DARK);
      return true;
    }

    case 'lane_decrease': {
      drawWidePlate(ctx, BLUE, WHITE, 116, 280);
      drawArrow(ctx, 164, 366, 164, 152, 24, 46, WHITE);
      drawArrow(ctx, 292, 366, 292, 152, 24, 46, WHITE);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 24;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(392, 366);
      ctx.lineTo(392, 276);
      ctx.lineTo(298, 212);
      ctx.stroke();
      return true;
    }

    case 'lane_closed': {
      drawWidePlate(ctx, WHITE, DARK, 116, 280);
      drawArrow(ctx, 136, 366, 136, 152, 22, 42, DARK);
      drawArrow(ctx, 250, 366, 250, 152, 22, 42, DARK);
      ctx.fillStyle = DARK;
      ctx.fillRect(362, 170, 22, 196);
      ctx.fillRect(322, 158, 102, 24);
      return true;
    }

    case 'escape_lane': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(284, 210, 44, 228);
      for (let r = 0; r < 5; r++) {
        for (let c = 0; c < 3; c++) {
          ctx.fillStyle = (r + c) % 2 === 0 ? RED : WHITE;
          ctx.fillRect(272 + c * 22, 86 + r * 24, 22, 24);
        }
      }
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 34;
      ctx.lineCap = 'butt';
      ctx.beginPath();
      ctx.moveTo(306, 396);
      ctx.quadraticCurveTo(286, 270, 146, 146);
      ctx.stroke();
      return true;
    }

    case 'advisory_speed_60': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 216px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۶۰', 256, 272);
      return true;
    }

    case 'heavy_vehicle_lane': {
      drawBlueRectFrame(ctx, BLUE);
      drawTruckSilhouette(ctx, 256, 256, 1.35, WHITE, false);
      return true;
    }

    case 'exit_100m':
    case 'exit_200m':
    case 'exit_300m': {
      drawTallPlate(ctx, BLUE, WHITE);
      const count = signKey === 'exit_300m' ? 3 : signKey === 'exit_200m' ? 2 : 1;
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 54px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(signKey === 'exit_300m' ? '300 m' : signKey === 'exit_200m' ? '200 m' : '100 m', 256, 108);
      for (let i = 0; i < count; i++) {
        const y0 = 166 + i * 94;
        ctx.beginPath();
        ctx.moveTo(156, y0);
        ctx.lineTo(356, y0 + 44);
        ctx.lineTo(356, y0 + 80);
        ctx.lineTo(156, y0 + 36);
        ctx.closePath();
        ctx.fill();
      }
      return true;
    }

    case 'school_info': {
      drawWidePlate(ctx, WHITE, DARK, 118, 276);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 88px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('مدرسه', 256, 256);
      return true;
    }

    // ---------------------------------------------------------
    // راهنمای مسیر و محلی (از اسکرین‌شات ۲)
    // ---------------------------------------------------------
    case 'guide_airport': {
      drawWidePlate(ctx, BLUE, WHITE, 128, 256);
      ctx.fillStyle = WHITE;
      // Vector airplane silhouette
      ctx.save();
      ctx.translate(94, 214);
      ctx.beginPath();
      ctx.moveTo(28, 0);
      ctx.lineTo(10, -4);
      ctx.lineTo(-10, -24);
      ctx.lineTo(-18, -24);
      ctx.lineTo(-8, -4);
      ctx.lineTo(-22, -4);
      ctx.lineTo(-28, -13);
      ctx.lineTo(-33, -13);
      ctx.lineTo(-29, 0);
      ctx.lineTo(-33, 13);
      ctx.lineTo(-28, 13);
      ctx.lineTo(-22, 4);
      ctx.lineTo(-8, 4);
      ctx.lineTo(-18, 24);
      ctx.lineTo(-10, 24);
      ctx.lineTo(10, 4);
      ctx.closePath();
      ctx.fill();
      ctx.restore();

      ctx.textAlign = 'center';
      ctx.font = 'bold 52px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('فرودگاه اصفهان', 292, 230);
      ctx.font = 'bold 38px Arial, sans-serif';
      ctx.fillText('← Esfahan Airport', 256, 314);
      return true;
    }

    case 'guide_distance_city': {
      drawWidePlate(ctx, BLUE, WHITE, 128, 256);
      ctx.fillStyle = WHITE;
      ctx.textAlign = 'center';
      ctx.font = 'bold 62px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('تهران   ۵۵ کیلومتر', 256, 230);
      ctx.font = 'bold 40px Arial, sans-serif';
      ctx.fillText('Tehran   55 km →', 256, 316);
      return true;
    }

    case 'guide_fork_blue': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 34;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 424);
      ctx.lineTo(256, 290);
      ctx.lineTo(156, 178);
      ctx.moveTo(256, 290);
      ctx.lineTo(356, 178);
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.textAlign = 'center';
      ctx.font = 'bold 46px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('کاشان', 140, 124);
      ctx.fillText('قم', 372, 124);
      return true;
    }

    case 'guide_highway_shield': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      ctx.fillStyle = BLUE;
      ctx.fillRect(62, 74, 388, 96);
      ctx.fillRect(62, 204, 388, 96);
      ctx.fillRect(62, 334, 388, 96);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 44px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('↑ خرمشهر (۲۴۸)', 256, 134);
      ctx.fillText('← آبادان (۱۵)', 256, 264);
      ctx.fillText('→ اهواز (۱۵)', 256, 394);
      return true;
    }

    case 'guide_crossroad_white': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(256, 412);
      ctx.lineTo(256, 142);
      ctx.moveTo(132, 286);
      ctx.lineTo(380, 286);
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.textAlign = 'center';
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('اراک', 256, 108);
      ctx.fillText('اصفهان', 120, 250);
      ctx.fillText('ساوه', 392, 250);
      return true;
    }

    case 'guide_mountain_pass': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      ctx.fillStyle = BLUE;
      ctx.fillRect(58, 72, 232, 82);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 38px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('گردنه حیران', 174, 126);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 8;
      for (let r = 0; r < 3; r++) {
        ctx.strokeRect(58, 174 + r * 72, 232, 62);
      }
      // Snow tire icons bottom right
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.arc(366, 356, 42, 0, Math.PI * 2);
      ctx.arc(406, 240, 38, 0, Math.PI * 2);
      ctx.stroke();
      return true;
    }

    case 'guide_neighbor_speed': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 44px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدودیت سرعت', 256, 92);
      [50, 90, 130].forEach((spd, i) => {
        const cy = 192 + i * 102;
        ctx.fillStyle = WHITE;
        ctx.beginPath();
        ctx.arc(256, cy, 42, 0, Math.PI * 2);
        ctx.fill();
        ctx.lineWidth = 10;
        ctx.strokeStyle = RED;
        ctx.stroke();
        ctx.fillStyle = DARK;
        ctx.font = 'bold 38px Arial, sans-serif';
        ctx.fillText(String(spd), 256, cy + 12);
      });
      return true;
    }

    case 'guide_camping_500m': {
      drawWidePlate(ctx, WHITE, DARK, 132, 248);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(354, 172);
      ctx.lineTo(424, 316);
      ctx.lineTo(284, 316);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.moveTo(354, 224);
      ctx.lineTo(384, 316);
      ctx.lineTo(324, 316);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = DARK;
      ctx.font = 'bold 56px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('۵۰۰ متر →', 168, 272);
      return true;
    }

    case 'guide_park_ride_arrow': {
      drawWidePlate(ctx, BLUE, WHITE, 132, 248);
      ctx.fillStyle = WHITE;
      ctx.fillRect(194, 164, 118, 84);
      ctx.fillStyle = BLUE;
      ctx.font = 'bold 64px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('P', 253, 228);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 54px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('← قطار شهری', 256, 326);
      return true;
    }

    // ---------------------------------------------------------
    // تابلوهای مکمل (از اسکرین‌شات ۴)
    // ---------------------------------------------------------
    case 'supp_hazard_length': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      drawArrow(ctx, 84, 336, 84, 176, 18, 36, DARK);
      drawArrow(ctx, 428, 336, 428, 176, 18, 36, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 56px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('... کیلومتر', 256, 256);
      return true;
    }

    case 'supp_parking_len_right': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      drawArrow(ctx, 118, 286, 396, 286, 22, 46, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 68px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('10 m', 256, 228);
      return true;
    }

    case 'supp_parking_len_both': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      drawArrow(ctx, 244, 286, 84, 286, 20, 42, DARK);
      drawArrow(ctx, 268, 286, 428, 286, 20, 42, DARK);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 8;
      ctx.beginPath();
      ctx.moveTo(256, 166);
      ctx.lineTo(256, 344);
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.font = 'bold 54px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('5 m     5 m', 256, 222);
      return true;
    }

    case 'supp_distance_200m': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 92px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۲۰۰ متر', 256, 258);
      return true;
    }

    case 'supp_trucks_only': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      drawTruckSilhouette(ctx, 256, 252, 1.15, DARK, false);
      return true;
    }

    case 'supp_trailers_only': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      drawTruckSilhouette(ctx, 256, 252, 1.12, DARK, true);
      return true;
    }

    case 'supp_except_tram': {
      drawWidePlate(ctx, WHITE, DARK, 128, 256);
      ctx.fillStyle = DARK;
      ctx.fillRect(156, 164, 200, 88);
      ctx.fillStyle = WHITE;
      ctx.fillRect(178, 182, 44, 34);
      ctx.fillRect(234, 182, 44, 34);
      ctx.fillRect(290, 182, 44, 34);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 54px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('به غیر از', 256, 336);
      return true;
    }

    case 'supp_snow_ice': {
      drawWidePlate(ctx, WHITE, DARK, 146, 220);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 18;
      ctx.lineCap = 'round';
      for (let i = 0; i < 3; i++) {
        const a = (i * Math.PI) / 3;
        ctx.beginPath();
        ctx.moveTo(256 - Math.cos(a) * 76, 256 - Math.sin(a) * 76);
        ctx.lineTo(256 + Math.cos(a) * 76, 256 + Math.sin(a) * 76);
        ctx.stroke();
      }
      return true;
    }

    case 'supp_priority_curve': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 48;
      ctx.lineCap = 'butt';
      ctx.beginPath();
      ctx.moveTo(276, 424);
      ctx.quadraticCurveTo(276, 256, 424, 256);
      ctx.stroke();
      ctx.lineWidth = 20;
      ctx.beginPath();
      ctx.moveTo(276, 88);
      ctx.lineTo(276, 244);
      ctx.moveTo(88, 256);
      ctx.lineTo(244, 256);
      ctx.stroke();
      return true;
    }

    // ---------------------------------------------------------
    // تکمیل علائم انتظامی و دستوری (بر اساس اسکرین‌شات و لیست کامل)
    // ---------------------------------------------------------
    case 'no_moped': {
      drawRedCircleFrame(ctx);
      ctx.strokeStyle = DARK;
      ctx.fillStyle = DARK;
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.arc(174, 306, 36, 0, Math.PI * 2);
      ctx.arc(338, 306, 36, 0, Math.PI * 2);
      ctx.stroke();
      // Frame + step-through moped body + handlebars
      ctx.beginPath();
      ctx.moveTo(174, 306);
      ctx.lineTo(222, 232);
      ctx.lineTo(286, 266);
      ctx.lineTo(312, 198);
      ctx.lineTo(338, 306);
      ctx.moveTo(294, 198);
      ctx.lineTo(334, 198);
      ctx.moveTo(202, 224);
      ctx.lineTo(244, 224);
      ctx.stroke();
      // Small engine block & pedal crank
      ctx.beginPath();
      ctx.arc(254, 294, 22, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'no_animal_carts': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 12;
      ctx.lineCap = 'round';
      // Cart body (left)
      ctx.fillRect(142, 240, 108, 44);
      ctx.beginPath();
      ctx.arc(196, 298, 36, 0, Math.PI * 2);
      ctx.stroke();
      // Hitch shaft
      ctx.beginPath();
      ctx.moveTo(250, 268);
      ctx.lineTo(310, 252);
      ctx.stroke();
      // Horse silhouette (right)
      ctx.beginPath();
      ctx.ellipse(322, 250, 38, 18, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(346, 242);
      ctx.lineTo(368, 202);
      ctx.lineTo(388, 214);
      ctx.moveTo(296, 264);
      ctx.lineTo(290, 326);
      ctx.moveTo(344, 264);
      ctx.lineTo(354, 326);
      ctx.stroke();
      return true;
    }

    case 'no_car_trailers': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.strokeStyle = DARK;
      // Utility trailer silhouette with drawbar
      ctx.fillRect(172, 206, 174, 86);
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.moveTo(116, 292);
      ctx.lineTo(174, 292);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(258, 316, 30, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(258, 316, 12, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'max_weight_5t': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 172px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۵t', 256, 266);
      return true;
    }

    case 'max_height_3_5': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(226, 84);
      ctx.lineTo(286, 84);
      ctx.lineTo(256, 132);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(226, 428);
      ctx.lineTo(286, 428);
      ctx.lineTo(256, 380);
      ctx.closePath();
      ctx.fill();
      ctx.font = 'bold 104px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('3.5m', 256, 260);
      return true;
    }

    case 'max_height_2_9': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(226, 84);
      ctx.lineTo(286, 84);
      ctx.lineTo(256, 132);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(226, 428);
      ctx.lineTo(286, 428);
      ctx.lineTo(256, 380);
      ctx.closePath();
      ctx.fill();
      ctx.font = 'bold 104px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('2.9m', 256, 260);
      return true;
    }

    case 'blank_warning_triangle': {
      drawTriangleFrame(ctx, false);
      return true;
    }
    case 'speed_50': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 190px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۵۰', 256, 270);
      return true;
    }
    case 'max_weight_5_5t': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 124px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('5.5t', 256, 266);
      return true;
    }
    case 'max_axle_weight_2_4t': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.fillRect(156, 318, 200, 18);
      ctx.beginPath();
      ctx.arc(166, 327, 30, 0, Math.PI * 2);
      ctx.arc(346, 327, 30, 0, Math.PI * 2);
      ctx.fill();
      drawArrow(ctx, 256, 226, 256, 300, 16, 34, DARK);
      ctx.font = 'bold 92px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('2.4t', 256, 164);
      return true;
    }
    case 'warn_end_divider': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      // Divider island at bottom center
      ctx.beginPath();
      ctx.moveTo(240, 412);
      ctx.lineTo(240, 356);
      ctx.quadraticCurveTo(256, 324, 272, 356);
      ctx.lineTo(272, 412);
      ctx.closePath();
      ctx.fill();
      drawArrow(ctx, 198, 240, 198, 396, 18, 34, DARK);
      drawArrow(ctx, 314, 396, 314, 240, 18, 34, DARK);
      return true;
    }
    case 'speed_camera': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(142, 188, 176, 136, 16);
      ctx.fill();
      ctx.fillRect(326, 204, 40, 104);
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(216, 256, 40, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.arc(216, 256, 22, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'police_stop': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = RED;
      ctx.fillRect(72, 232, 368, 48);
      ctx.fillStyle = DARK;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.font = 'bold 68px Arial, sans-serif';
      ctx.fillText('STOP', 256, 174);
      ctx.font = 'bold 58px Arial, sans-serif';
      ctx.fillText('POLICE', 256, 342);
      return true;
    }

    case 'end_speed_50': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      ctx.beginPath();
      ctx.arc(256, 256, 236, 0, Math.PI * 2);
      ctx.lineWidth = 14;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      ctx.fillStyle = SLATE;
      ctx.font = 'bold 184px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۵۰', 256, 268);
      drawEndStripes(ctx);
      return true;
    }

    case 'end_no_parking_zone': {
      drawWhiteSquareFrame(ctx, DARK, '#f1f5f9');
      ctx.beginPath();
      ctx.arc(256, 256, 136, 0, Math.PI * 2);
      ctx.fillStyle = '#cbd5e1';
      ctx.fill();
      ctx.lineWidth = 26;
      ctx.strokeStyle = SLATE;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(166, 166);
      ctx.lineTo(346, 346);
      ctx.stroke();
      drawEndStripes(ctx);
      return true;
    }

    case 'no_buses': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(128, 194, 256, 108, 18);
      ctx.fill();
      ctx.fillStyle = WHITE;
      for (let wx = 148; wx <= 316; wx += 54) {
        ctx.fillRect(wx, 212, 42, 42);
      }
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.arc(182, 316, 24, 0, Math.PI * 2);
      ctx.arc(330, 316, 24, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'no_equestrians': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = DARK;
      ctx.strokeStyle = DARK;
      ctx.lineCap = 'round';
      // Horse body
      ctx.beginPath();
      ctx.ellipse(252, 268, 66, 26, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.moveTo(298, 256);
      ctx.lineTo(334, 198);
      ctx.lineTo(362, 214);
      ctx.moveTo(202, 286);
      ctx.lineTo(188, 354);
      ctx.moveTo(222, 288);
      ctx.lineTo(232, 354);
      ctx.moveTo(292, 286);
      ctx.lineTo(286, 354);
      ctx.moveTo(310, 284);
      ctx.lineTo(336, 344);
      ctx.stroke();
      // Rider
      ctx.beginPath();
      ctx.arc(254, 162, 22, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(254, 188);
      ctx.lineTo(246, 252);
      ctx.stroke();
      return true;
    }

    case 'no_water_polluting': {
      drawRedCircleFrame(ctx);
      ctx.fillStyle = AMBER;
      ctx.beginPath();
      ctx.roundRect(178, 134, 156, 108, 22);
      ctx.fill();
      ctx.lineWidth = 10;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.fillRect(166, 248, 180, 28);
      ctx.beginPath();
      ctx.arc(204, 294, 20, 0, Math.PI * 2);
      ctx.arc(308, 294, 20, 0, Math.PI * 2);
      ctx.fill();
      // Blue water waves below
      ctx.strokeStyle = BLUE;
      ctx.lineWidth = 16;
      ctx.lineCap = 'round';
      for (const wy of [340, 372]) {
        ctx.beginPath();
        ctx.moveTo(148, wy);
        ctx.quadraticCurveTo(202, wy - 20, 256, wy);
        ctx.quadraticCurveTo(310, wy + 20, 364, wy);
        ctx.stroke();
      }
      return true;
    }

    case 'mandatory_left_right': {
      drawBlueCircleFrame(ctx);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 34;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 388);
      ctx.lineTo(256, 240);
      ctx.quadraticCurveTo(256, 198, 208, 198);
      ctx.lineTo(156, 198);
      ctx.moveTo(256, 240);
      ctx.quadraticCurveTo(256, 198, 304, 198);
      ctx.lineTo(356, 198);
      ctx.stroke();
      drawArrow(ctx, 206, 198, 118, 198, 34, 60, WHITE);
      drawArrow(ctx, 306, 198, 394, 198, 34, 60, WHITE);
      return true;
    }

    case 'equestrian_lane': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.strokeStyle = WHITE;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.ellipse(252, 272, 66, 26, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.moveTo(298, 260);
      ctx.lineTo(334, 202);
      ctx.lineTo(362, 218);
      ctx.moveTo(202, 290);
      ctx.lineTo(188, 358);
      ctx.moveTo(222, 292);
      ctx.lineTo(232, 358);
      ctx.moveTo(292, 290);
      ctx.lineTo(286, 358);
      ctx.moveTo(310, 288);
      ctx.lineTo(336, 348);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(254, 166, 22, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(254, 192);
      ctx.lineTo(246, 256);
      ctx.stroke();
      return true;
    }

    case 'shared_pedestrian_cycle_lane': {
      drawBlueCircleFrame(ctx);
      // Pedestrian (top half)
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(256, 116, 18, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 16;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 140);
      ctx.lineTo(256, 192);
      ctx.moveTo(230, 164);
      ctx.lineTo(282, 164);
      ctx.moveTo(256, 192);
      ctx.lineTo(234, 232);
      ctx.moveTo(256, 192);
      ctx.lineTo(278, 232);
      ctx.stroke();
      // Horizontal white divider
      ctx.fillRect(102, 252, 308, 12);
      // Bicycle (bottom half)
      ctx.lineWidth = 12;
      ctx.beginPath();
      ctx.arc(198, 352, 34, 0, Math.PI * 2);
      ctx.arc(314, 352, 34, 0, Math.PI * 2);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(198, 352);
      ctx.lineTo(248, 314);
      ctx.lineTo(296, 314);
      ctx.lineTo(314, 352);
      ctx.moveTo(248, 314);
      ctx.lineTo(256, 352);
      ctx.stroke();
      return true;
    }

    case 'seatbelt_mandatory': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.strokeStyle = WHITE;
      ctx.lineCap = 'round';
      // Seated driver head + torso
      ctx.beginPath();
      ctx.arc(256, 166, 30, 0, Math.PI * 2);
      ctx.fill();
      ctx.beginPath();
      ctx.roundRect(198, 212, 116, 138, 32);
      ctx.fill();
      // Diagonal seatbelt stripe (blue cutout across torso)
      ctx.strokeStyle = BLUE;
      ctx.lineWidth = 22;
      ctx.beginPath();
      ctx.moveTo(204, 218);
      ctx.lineTo(310, 344);
      ctx.stroke();
      return true;
    }

    case 'end_min_speed': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 184px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۵۰', 256, 268);
      drawSlash(ctx, RED);
      return true;
    }

    // ---------------------------------------------------------
    // ۱۴ علامت جدید از اسکرین‌شات‌های باکیفیت انتظامی و دستوری
    // ---------------------------------------------------------
    case 'no_all_vehicles_combo': {
      drawRedCircleFrame(ctx);
      // Car on top
      drawMiniCar(ctx, 256, 134, 0.72, DARK);
      // Horse cart on right
      ctx.fillStyle = DARK;
      ctx.fillRect(300, 238, 66, 30);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 10;
      ctx.beginPath();
      ctx.arc(334, 278, 22, 0, Math.PI * 2);
      ctx.stroke();
      // Motorcycle on bottom-left
      ctx.beginPath();
      ctx.arc(178, 326, 26, 0, Math.PI * 2);
      ctx.arc(266, 326, 26, 0, Math.PI * 2);
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(178, 326);
      ctx.lineTo(222, 276);
      ctx.lineTo(256, 276);
      ctx.lineTo(266, 326);
      ctx.stroke();
      drawSlash(ctx, RED);
      return true;
    }

    case 'mandatory_pass_right': {
      drawBlueCircleFrame(ctx);
      drawArrow(ctx, 136, 256, 386, 256, 42, 78, WHITE);
      return true;
    }

    case 'mandatory_pass_left': {
      drawBlueCircleFrame(ctx);
      drawArrow(ctx, 376, 256, 126, 256, 42, 78, WHITE);
      return true;
    }

    case 'min_speed_30': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 190px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۳۰', 256, 270);
      return true;
    }

    case 'end_min_speed_30': {
      drawBlueCircleFrame(ctx);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 184px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('۳۰', 256, 268);
      ctx.save();
      ctx.strokeStyle = RED;
      ctx.lineWidth = 34;
      ctx.beginPath();
      ctx.moveTo(404, 108);
      ctx.lineTo(108, 404);
      ctx.stroke();
      ctx.restore();
      return true;
    }

    case 'hazmat_mandatory_route': {
      drawTallPlate(ctx, WHITE, DARK);
      // Orange hazmat rectangle on top
      ctx.fillStyle = '#ea580c';
      ctx.beginPath();
      ctx.roundRect(198, 66, 116, 106, 12);
      ctx.fill();
      ctx.lineWidth = 8;
      ctx.strokeStyle = DARK;
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.fillRect(192, 182, 128, 16);
      ctx.beginPath();
      ctx.arc(216, 206, 14, 0, Math.PI * 2);
      ctx.arc(296, 206, 14, 0, Math.PI * 2);
      ctx.fill();
      // Blue mandatory left-turn circle below
      ctx.beginPath();
      ctx.arc(256, 344, 88, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(290, 396);
      ctx.lineTo(290, 336);
      ctx.quadraticCurveTo(290, 314, 266, 314);
      ctx.lineTo(222, 314);
      ctx.stroke();
      drawArrow(ctx, 256, 314, 200, 314, 22, 40, WHITE);
      return true;
    }

    case 'separated_pedestrian_cycle_lane': {
      drawBlueCircleFrame(ctx);
      // Vertical divider
      ctx.fillStyle = WHITE;
      ctx.fillRect(250, 48, 12, 416);
      // Bicycle on left half
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 11;
      ctx.beginPath();
      ctx.arc(124, 294, 30, 0, Math.PI * 2);
      ctx.arc(212, 294, 30, 0, Math.PI * 2);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(124, 294);
      ctx.lineTo(164, 250);
      ctx.lineTo(200, 250);
      ctx.lineTo(212, 294);
      ctx.moveTo(164, 250);
      ctx.lineTo(170, 294);
      ctx.stroke();
      // Adult + child on right half
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.arc(322, 168, 18, 0, Math.PI * 2);
      ctx.arc(388, 240, 14, 0, Math.PI * 2);
      ctx.fill();
      ctx.lineWidth = 18;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(322, 192);
      ctx.lineTo(322, 282);
      ctx.moveTo(322, 212);
      ctx.lineTo(292, 254);
      ctx.moveTo(322, 214);
      ctx.lineTo(362, 254);
      ctx.moveTo(322, 282);
      ctx.lineTo(300, 356);
      ctx.moveTo(322, 282);
      ctx.lineTo(344, 356);
      ctx.moveTo(388, 258);
      ctx.lineTo(388, 314);
      ctx.moveTo(388, 272);
      ctx.lineTo(362, 254);
      ctx.moveTo(388, 314);
      ctx.lineTo(372, 356);
      ctx.moveTo(388, 314);
      ctx.lineTo(404, 356);
      ctx.stroke();
      return true;
    }

    case 'lane_max_speeds': {
      drawBlueRectFrame(ctx, BLUE);
      const cols = [132, 256, 380];
      const vals = ['100', '80', '50'];
      cols.forEach((lx, i) => {
        drawArrow(ctx, lx, 420, lx, 108, 22, 46, WHITE);
        ctx.beginPath();
        ctx.arc(lx, 266, 48, 0, Math.PI * 2);
        ctx.fillStyle = WHITE;
        ctx.fill();
        ctx.lineWidth = 14;
        ctx.strokeStyle = RED;
        ctx.stroke();
        ctx.fillStyle = DARK;
        ctx.font = 'bold 42px Arial, sans-serif';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(vals[i], lx, 268);
      });
      return true;
    }

    case 'lane_min_speed_single': {
      drawBlueRectFrame(ctx, BLUE);
      drawArrow(ctx, 184, 420, 184, 108, 28, 56, WHITE);
      drawArrow(ctx, 328, 420, 328, 108, 28, 56, WHITE);
      ctx.beginPath();
      ctx.arc(184, 268, 54, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.lineWidth = 8;
      ctx.strokeStyle = WHITE;
      ctx.stroke();
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 54px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('50', 184, 270);
      return true;
    }

    case 'lane_min_speeds_multi': {
      drawBlueRectFrame(ctx, BLUE);
      const cols = [132, 256, 380];
      cols.forEach((lx, i) => {
        drawArrow(ctx, lx, 420, lx, 108, 22, 46, WHITE);
        if (i < 2) {
          ctx.beginPath();
          ctx.arc(lx, 266, 48, 0, Math.PI * 2);
          ctx.fillStyle = BLUE;
          ctx.fill();
          ctx.lineWidth = 8;
          ctx.strokeStyle = WHITE;
          ctx.stroke();
          ctx.fillStyle = WHITE;
          ctx.font = 'bold 46px Arial, sans-serif';
          ctx.textAlign = 'center';
          ctx.textBaseline = 'middle';
          ctx.fillText(i === 0 ? '80' : '50', lx, 268);
        }
      });
      return true;
    }

    case 'one_way_horizontal': {
      drawWidePlate(ctx, BLUE, DARK, 136, 240);
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 14;
      ctx.strokeRect(46, 154, 420, 204);
      drawArrow(ctx, 96, 256, 424, 256, 48, 84, WHITE);
      return true;
    }

    case 'reserved_bus_lane_left':
    case 'reserved_bus_lane_center': {
      drawWhiteSquareFrame(ctx, DARK, WHITE);
      const badgeX = signKey === 'reserved_bus_lane_left' ? 140 : 256;
      // 2 downward arrows (left & center) + 1 upward arrow (right)
      drawArrow(ctx, 140, 96, 140, 412, 18, 38, DARK);
      drawArrow(ctx, 256, 96, 256, 412, 18, 38, DARK);
      drawArrow(ctx, 372, 412, 372, 96, 18, 38, DARK);
      // Blue bus badge
      ctx.beginPath();
      ctx.arc(badgeX, 252, 46, 0, Math.PI * 2);
      ctx.fillStyle = BLUE;
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.roundRect(badgeX - 24, 226, 48, 42, 8);
      ctx.fill();
      ctx.fillStyle = BLUE;
      ctx.fillRect(badgeX - 18, 232, 36, 16);
      return true;
    }

    case 'lane_preselection': {
      drawBlueRectFrame(ctx, BLUE);
      // Left dashed vertical lane
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 10;
      ctx.setLineDash([28, 20]);
      ctx.beginPath();
      ctx.moveTo(192, 68);
      ctx.lineTo(192, 444);
      ctx.moveTo(320, 68);
      ctx.lineTo(320, 444);
      ctx.stroke();
      ctx.setLineDash([]);
      // Lane arrows: straight + branch left, and right branch
      drawArrow(ctx, 220, 412, 220, 108, 22, 44, WHITE);
      drawArrow(ctx, 220, 290, 114, 174, 18, 38, WHITE);
      drawArrow(ctx, 300, 412, 300, 270, 22, 22, WHITE);
      drawArrow(ctx, 300, 278, 396, 174, 20, 40, WHITE);
      return true;
    }

    // ---------------------------------------------------------
    // ۸ علامت اخطاری جدید از اسکرین‌شات‌های باکیفیت
    // ---------------------------------------------------------
    case 'warn_steep_up_car': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(386, 264);
      ctx.lineTo(386, 396);
      ctx.lineTo(136, 396);
      ctx.closePath();
      ctx.fill();
      ctx.save();
      ctx.translate(248, 308);
      ctx.rotate(-0.46);
      ctx.fillStyle = DARK;
      ctx.fillRect(-44, -14, 88, 24);
      ctx.beginPath();
      ctx.moveTo(-28, -14);
      ctx.lineTo(-14, -34);
      ctx.lineTo(18, -34);
      ctx.lineTo(30, -14);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.arc(-22, 14, 12, 0, Math.PI * 2);
      ctx.arc(22, 14, 12, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
      return true;
    }

    case 'warn_steep_down_car': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(126, 264);
      ctx.lineTo(376, 396);
      ctx.lineTo(126, 396);
      ctx.closePath();
      ctx.fill();
      ctx.save();
      ctx.translate(264, 308);
      ctx.rotate(0.46);
      ctx.fillStyle = DARK;
      ctx.fillRect(-44, -14, 88, 24);
      ctx.beginPath();
      ctx.moveTo(-28, -14);
      ctx.lineTo(-14, -34);
      ctx.lineTo(18, -34);
      ctx.lineTo(30, -14);
      ctx.closePath();
      ctx.fill();
      ctx.beginPath();
      ctx.arc(-22, 14, 12, 0, Math.PI * 2);
      ctx.arc(22, 14, 12, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
      return true;
    }

    case 'warn_crosswind_right': {
      drawTriangleFrame(ctx, false);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 14;
      ctx.beginPath();
      ctx.moveTo(324, 396);
      ctx.lineTo(324, 224);
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(320, 232);
      ctx.lineTo(170, 272);
      ctx.lineTo(178, 298);
      ctx.lineTo(320, 286);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(258, 240, 26, 48);
      ctx.fillRect(206, 256, 22, 38);
      return true;
    }

    case 'warn_pedestrians_no_zebra': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.arc(256, 212, 20, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 236);
      ctx.lineTo(256, 314);
      ctx.moveTo(256, 254);
      ctx.lineTo(212, 296);
      ctx.moveTo(256, 254);
      ctx.lineTo(300, 294);
      ctx.moveTo(256, 314);
      ctx.lineTo(222, 392);
      ctx.moveTo(256, 314);
      ctx.lineTo(292, 392);
      ctx.stroke();
      return true;
    }

    case 'warn_skew_junction_left': {
      drawTriangleFrame(ctx, false);
      ctx.fillStyle = DARK;
      ctx.fillRect(246, 208, 36, 184);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 28;
      ctx.lineCap = 'butt';
      ctx.beginPath();
      ctx.moveTo(256, 292);
      ctx.lineTo(192, 226);
      ctx.stroke();
      return true;
    }

    case 'warn_priority_intersection': {
      drawTriangleFrame(ctx, false);
      drawArrow(ctx, 256, 392, 256, 184, 38, 68, DARK);
      ctx.fillStyle = DARK;
      ctx.fillRect(172, 282, 168, 34);
      return true;
    }

    case 'warn_railway_300m_post':
    case 'warn_railway_barrier_300m_post': {
      ctx.fillStyle = WHITE;
      ctx.fillRect(0, 0, 512, 512);
      // Mini triangle on top half
      ctx.beginPath();
      ctx.moveTo(256, 30);
      ctx.lineTo(372, 224);
      ctx.lineTo(140, 224);
      ctx.closePath();
      ctx.fillStyle = WHITE;
      ctx.fill();
      ctx.lineJoin = 'round';
      ctx.lineWidth = 24;
      ctx.strokeStyle = RED;
      ctx.stroke();
      ctx.fillStyle = DARK;
      if (signKey === 'warn_railway_barrier_300m_post') {
        ctx.fillRect(194, 156, 124, 12);
        ctx.fillRect(194, 184, 124, 12);
        for (let px = 204; px <= 304; px += 20) {
          ctx.fillRect(px, 144, 10, 60);
        }
      } else {
        ctx.fillRect(210, 158, 92, 28);
        ctx.fillRect(268, 134, 34, 28);
        ctx.fillRect(216, 138, 14, 24);
        ctx.beginPath();
        ctx.arc(226, 194, 10, 0, Math.PI * 2);
        ctx.arc(256, 194, 10, 0, Math.PI * 2);
        ctx.arc(286, 194, 10, 0, Math.PI * 2);
        ctx.fill();
      }
      // 3-stripe 300m vertical post on bottom half
      ctx.fillStyle = WHITE;
      ctx.fillRect(222, 244, 68, 244);
      ctx.lineWidth = 6;
      ctx.strokeStyle = DARK;
      ctx.strokeRect(222, 244, 68, 244);
      ctx.strokeStyle = RED;
      ctx.lineWidth = 24;
      for (const y of [292, 356, 420]) {
        ctx.beginPath();
        ctx.moveTo(222, y - 18);
        ctx.lineTo(290, y + 18);
        ctx.stroke();
      }
      return true;
    }

    // ---------------------------------------------------------
    // اخباری جدید (تکمیل‌شده از اسکرین‌شات‌های لیست اخباری)
    // ---------------------------------------------------------
    case 'first_aid_cross': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(92, 92, 328, 328);
      ctx.fillStyle = RED;
      ctx.fillRect(222, 136, 68, 240);
      ctx.fillRect(136, 222, 240, 68);
      return true;
    }

    case 'rest_area_combined': {
      drawTallPlate(ctx, BLUE, WHITE);
      ctx.fillStyle = WHITE;
      ctx.fillRect(172, 72, 168, 294);
      // Tent on top
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.moveTo(256, 94);
      ctx.lineTo(318, 200);
      ctx.lineTo(194, 200);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.beginPath();
      ctx.moveTo(256, 142);
      ctx.lineTo(278, 200);
      ctx.lineTo(234, 200);
      ctx.closePath();
      ctx.fill();
      // Caravan below
      ctx.fillStyle = DARK;
      ctx.beginPath();
      ctx.roundRect(198, 244, 108, 60, 12);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.fillRect(216, 258, 38, 24);
      ctx.fillStyle = DARK;
      ctx.fillRect(304, 294, 22, 8);
      ctx.beginPath();
      ctx.arc(246, 308, 14, 0, Math.PI * 2);
      ctx.fill();
      return true;
    }

    case 'pedestrian_underpass_ramp': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      // Ramp triangle
      ctx.beginPath();
      ctx.moveTo(106, 392);
      ctx.lineTo(406, 392);
      ctx.lineTo(406, 268);
      ctx.closePath();
      ctx.fill();
      // Walking figure on slope
      ctx.beginPath();
      ctx.arc(246, 146, 22, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(246, 174);
      ctx.lineTo(240, 250);
      ctx.lineTo(202, 336);
      ctx.moveTo(240, 250);
      ctx.lineTo(286, 308);
      ctx.moveTo(244, 194);
      ctx.lineTo(294, 224);
      ctx.moveTo(244, 194);
      ctx.lineTo(198, 236);
      ctx.stroke();
      return true;
    }

    case 'pedestrian_crossing_blue': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      for (let i = 0; i < 4; i++) {
        const bx = 112 + i * 74;
        ctx.beginPath();
        ctx.moveTo(bx, 410);
        ctx.lineTo(bx + 38, 410);
        ctx.lineTo(bx + 54, 344);
        ctx.lineTo(bx + 22, 344);
        ctx.closePath();
        ctx.fill();
      }
      ctx.beginPath();
      ctx.arc(256, 144, 24, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 24;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(256, 174);
      ctx.lineTo(250, 260);
      ctx.lineTo(206, 356);
      ctx.moveTo(250, 260);
      ctx.lineTo(304, 356);
      ctx.moveTo(254, 194);
      ctx.lineTo(202, 250);
      ctx.moveTo(254, 194);
      ctx.lineTo(308, 246);
      ctx.stroke();
      return true;
    }

    case 'park_and_ride_metro': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 260px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('P', 194, 236);
      ctx.font = 'bold 74px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('مترو', 332, 366);
      return true;
    }

    case 'park_and_ride_tram': {
      drawBlueRectFrame(ctx, BLUE);
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 180px Arial, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText('P', 160, 166);
      // Front tram/train silhouette at bottom
      ctx.beginPath();
      ctx.roundRect(148, 256, 216, 134, 24);
      ctx.fill();
      ctx.fillStyle = BLUE;
      ctx.fillRect(172, 276, 76, 48);
      ctx.fillRect(264, 276, 76, 48);
      ctx.beginPath();
      ctx.arc(182, 358, 12, 0, Math.PI * 2);
      ctx.arc(330, 358, 12, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = WHITE;
      ctx.lineWidth = 10;
      ctx.beginPath();
      ctx.moveTo(154, 414);
      ctx.lineTo(186, 390);
      ctx.moveTo(358, 414);
      ctx.lineTo(326, 390);
      ctx.stroke();
      return true;
    }

    case 'no_parking_zone_hours':
    case 'no_parking_zone_hours_end': {
      drawTallPlate(ctx, WHITE, DARK);
      const isEnd = signKey === 'no_parking_zone_hours_end';
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.beginPath();
      ctx.arc(256, 246, 82, 0, Math.PI * 2);
      ctx.fillStyle = isEnd ? '#94a3b8' : BLUE;
      ctx.fill();
      ctx.lineWidth = 22;
      ctx.strokeStyle = isEnd ? SLATE : RED;
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(200, 190);
      ctx.lineTo(312, 302);
      ctx.stroke();
      ctx.fillStyle = DARK;
      ctx.font = 'bold 34px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('از ۷ الی ۱۹', 256, 398);
      if (isEnd) {
        ctx.save();
        ctx.beginPath();
        ctx.roundRect(150, 30, 212, 452, 20);
        ctx.clip();
        ctx.strokeStyle = DARK;
        ctx.lineWidth = 10;
        for (let off = -24; off <= 24; off += 12) {
          ctx.beginPath();
          ctx.moveTo(154 + off, 434 + off * 0.45);
          ctx.lineTo(358 + off * 0.45, 92 + off);
          ctx.stroke();
        }
        ctx.restore();
      }
      return true;
    }

    case 'free_parking_zone_end': {
      drawTallPlate(ctx, WHITE, DARK);
      ctx.fillStyle = DARK;
      ctx.font = 'bold 42px Vazirmatn, Tahoma, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('محدوده', 256, 98);
      ctx.fillStyle = '#475569';
      ctx.beginPath();
      ctx.roundRect(176, 176, 160, 168, 16);
      ctx.fill();
      ctx.fillStyle = WHITE;
      ctx.font = 'bold 122px Arial, sans-serif';
      ctx.textBaseline = 'middle';
      ctx.fillText('P', 256, 264);
      ctx.save();
      ctx.beginPath();
      ctx.roundRect(150, 30, 212, 452, 20);
      ctx.clip();
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 10;
      for (let off = -24; off <= 24; off += 12) {
        ctx.beginPath();
        ctx.moveTo(154 + off, 434 + off * 0.45);
        ctx.lineTo(358 + off * 0.45, 92 + off);
        ctx.stroke();
      }
      ctx.restore();
      return true;
    }

    case 'lane_increase_branch': {
      drawWidePlate(ctx, WHITE, DARK, 116, 280);
      drawArrow(ctx, 134, 366, 134, 152, 22, 42, DARK);
      drawArrow(ctx, 250, 366, 250, 152, 22, 42, DARK);
      ctx.strokeStyle = DARK;
      ctx.lineWidth = 22;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(250, 318);
      ctx.lineTo(366, 254);
      ctx.lineTo(366, 182);
      ctx.stroke();
      drawArrow(ctx, 366, 226, 366, 152, 22, 42, DARK);
      return true;
    }

    case 'city_entry_white':
    case 'city_exit_white': {
      drawWidePlate(ctx, WHITE, DARK, 128, 256);
      ctx.fillStyle = DARK;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.font = 'bold 92px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('بم', 256, 214);
      ctx.font = 'bold 52px Arial, sans-serif';
      ctx.fillText('Bam', 256, 308);
      if (signKey === 'city_exit_white') {
        drawRedRectSlash(ctx);
      }
      return true;
    }

    case 'residential_city_start':
    case 'residential_city_end': {
      drawWidePlate(ctx, WHITE, DARK, 108, 296);
      ctx.fillStyle = DARK;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.font = 'bold 58px Vazirmatn, Tahoma, sans-serif';
      ctx.fillText('بم', 256, 156);
      ctx.font = 'bold 34px Arial, sans-serif';
      ctx.fillText('Bam', 256, 208);
      ctx.beginPath();
      ctx.moveTo(48, 384);
      ctx.lineTo(48, 308);
      ctx.lineTo(86, 286);
      ctx.lineTo(116, 308);
      ctx.lineTo(138, 308);
      ctx.lineTo(156, 232);
      ctx.lineTo(174, 308);
      ctx.lineTo(208, 308);
      ctx.lineTo(208, 282);
      ctx.lineTo(254, 282);
      ctx.lineTo(254, 332);
      ctx.lineTo(298, 332);
      ctx.lineTo(298, 294);
      ctx.lineTo(354, 294);
      ctx.lineTo(354, 322);
      ctx.lineTo(392, 322);
      ctx.lineTo(392, 276);
      ctx.lineTo(464, 276);
      ctx.lineTo(464, 384);
      ctx.closePath();
      ctx.fill();
      if (signKey === 'residential_city_end') {
        drawRedRectSlash(ctx);
      }
      return true;
    }

    default:
      return false;
  }
}
