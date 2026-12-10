package com.smartoven.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ---------- Базовая палитра «графит + раскалённый металл» ----------

// Фоны и поверхности (от самого тёмного к светлому)
val Graphite950 = Color(0xFF0B0C0F)   // фон приложения
val Graphite900 = Color(0xFF121418)   // нижняя панель, шиты
val Graphite850 = Color(0xFF171A1F)   // карточки
val Graphite800 = Color(0xFF1E2128)   // карточки второго уровня, поля
val Graphite700 = Color(0xFF282C35)   // выделения, треки
val Graphite600 = Color(0xFF353A45)   // обводки
val Graphite500 = Color(0xFF4A505D)

// Текст
val TextPrimary = Color(0xFFF1F2F4)
val TextSecondary = Color(0xFFA3A9B5)
val TextTertiary = Color(0xFF6B7280)

// Акцент — «жар»
val Ember = Color(0xFFFF7A3D)
val EmberBright = Color(0xFFFF9A5C)
val EmberDeep = Color(0xFFE5482A)
val EmberContainer = Color(0xFF3A1E12)
val OnEmberContainer = Color(0xFFFFC2A1)

// Вторичный — янтарь (пауза, подсветка)
val Amber = Color(0xFFFFC46B)
val AmberContainer = Color(0xFF3A2C12)

// Холодный — вентилятор / охлаждение
val Frost = Color(0xFF7CC4FF)
val FrostContainer = Color(0xFF14283A)

// Статусы
val Success = Color(0xFF4ADE80)
val SuccessContainer = Color(0xFF12301E)
val Danger = Color(0xFFFF5A5F)
val DangerContainer = Color(0xFF3A1416)

// Градиенты
val HeatBrush = Brush.linearGradient(listOf(Amber, Ember, EmberDeep))
val EmberButtonBrush = Brush.horizontalGradient(listOf(EmberBright, Ember, EmberDeep))
