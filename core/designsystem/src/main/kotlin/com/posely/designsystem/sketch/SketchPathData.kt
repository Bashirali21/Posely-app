package com.posely.designsystem.sketch

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Path

/**
 * Pose outline geometry parsed once from normalised SVG path data
 * (coordinates 0..1 of the source photo's width and height).
 * Supports the absolute M, L, Q, C and Z commands the tracing pipeline emits.
 */
@Immutable
class SketchPathData private constructor(private val commands: List<Command>) {

    /**
     * Builds a [Path] scaled to a [width] x [height] box placed at [left], [top].
     * [mirrored] flips it horizontally, e.g. for the front camera.
     */
    fun toPath(left: Float, top: Float, width: Float, height: Float, mirrored: Boolean = false): Path {
        val path = Path()
        fun x(v: Float) = left + (if (mirrored) 1f - v else v) * width
        fun y(v: Float) = top + v * height
        for (c in commands) {
            val p = c.points
            when (c.op) {
                'M' -> path.moveTo(x(p[0]), y(p[1]))
                'L' -> path.lineTo(x(p[0]), y(p[1]))
                'Q' -> path.quadraticTo(x(p[0]), y(p[1]), x(p[2]), y(p[3]))
                'C' -> path.cubicTo(x(p[0]), y(p[1]), x(p[2]), y(p[3]), x(p[4]), y(p[5]))
                'Z' -> path.close()
            }
        }
        return path
    }

    private class Command(val op: Char, val points: FloatArray)

    companion object {
        private val Arity = mapOf('M' to 2, 'L' to 2, 'Q' to 4, 'C' to 6, 'Z' to 0)
        private val Token = Regex("[MLQCZmlqcz]|-?\\d*\\.?\\d+(?:[eE][-+]?\\d+)?")

        /** Parses path data; unknown commands are skipped rather than crashing the camera. */
        fun parse(data: String): SketchPathData {
            val tokens = Token.findAll(data).map { it.value }.toList()
            val commands = mutableListOf<Command>()
            var i = 0
            var op = 'M'
            while (i < tokens.size) {
                val t = tokens[i]
                if (t.length == 1 && t[0].isLetter()) {
                    op = t[0].uppercaseChar()
                    i++
                    if (op == 'Z') {
                        commands += Command('Z', FloatArray(0))
                        continue
                    }
                }
                val arity = Arity[op] ?: return SketchPathData(commands)
                if (arity == 0 || i + arity > tokens.size) break
                val pts = FloatArray(arity) { k -> tokens[i + k].toFloatOrNull() ?: 0f }
                commands += Command(op, pts)
                i += arity
                // Implicit repeats after M are lines, per the SVG spec.
                if (op == 'M') op = 'L'
            }
            return SketchPathData(commands)
        }
    }
}
