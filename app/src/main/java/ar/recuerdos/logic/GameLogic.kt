package ar.recuerdos.logic

import kotlin.random.Random

// Lógica pura de los juegos: sin Android, para poder probarla con tests de JVM.

/** Laberinto perfecto (un solo camino entre dos celdas) en una grilla size × size. */
data class Maze(val size: Int, val passages: Set<Pair<Int, Int>>) {
    fun canMove(a: Int, b: Int) = (a to b) in passages || (b to a) in passages

    /** Celda destino al moverse en una dirección, o null si hay pared o borde. */
    fun move(from: Int, dir: Dir): Int? {
        val r = from / size
        val c = from % size
        val (nr, nc) = r + dir.dr to c + dir.dc
        if (nr !in 0 until size || nc !in 0 until size) return null
        val to = nr * size + nc
        return if (canMove(from, to)) to else null
    }

    val goal get() = size * size - 1
}

enum class Dir(val dr: Int, val dc: Int, val label: String) {
    UP(-1, 0, "arriba"), DOWN(1, 0, "abajo"), LEFT(0, -1, "izquierda"), RIGHT(0, 1, "derecha")
}

fun maze(size: Int, random: Random = Random): Maze {
    require(size >= 2)
    val visited = mutableSetOf(0)
    val stack = mutableListOf(0)
    val passages = LinkedHashSet<Pair<Int, Int>>()
    while (stack.isNotEmpty()) {
        val cell = stack.last()
        val r = cell / size
        val c = cell % size
        val next = listOfNotNull(
            if (r > 0) cell - size else null,
            if (r < size - 1) cell + size else null,
            if (c > 0) cell - 1 else null,
            if (c < size - 1) cell + 1 else null,
        ).filter { it !in visited }
        if (next.isEmpty()) {
            stack.removeAt(stack.lastIndex)
        } else {
            val n = next.random(random)
            visited += n
            passages += cell to n
            stack += n
        }
    }
    return Maze(size, passages)
}

/** Tamaño del laberinto según el nivel: 4×4, 5×5, 7×7. */
fun mazeSize(level: Int) = when (level) { 1 -> 4; 2 -> 5; else -> 7 }

/** Mazo del memotest: cada índice aparece dos veces. Nivel 1 → 4 parejas, 2 → 6, 3 → 8. */
fun memoryDeck(level: Int, available: Int, random: Random = Random): List<Int> {
    val pairs = (2 + level * 2).coerceAtMost(available)
    val chosen = (0 until available).shuffled(random).take(pairs)
    return (chosen + chosen).shuffled(random)
}

/** Lado del rompecabezas según el nivel: 2×2, 3×3, 4×4. */
fun puzzleSide(level: Int) = level.coerceIn(1, 3) + 1

/** Orden mezclado de las piezas, nunca resuelto de entrada. */
fun puzzleOrder(side: Int, random: Random = Random): List<Int> {
    val solved = (0 until side * side).toList()
    val shuffled = solved.shuffled(random)
    return if (shuffled == solved) shuffled.drop(1) + shuffled.first() else shuffled
}

fun isSolved(order: List<Int>) = order.withIndex().all { (i, v) -> i == v }

/** Sopa de letras: cada palabra en su propia fila, de izquierda a derecha. */
data class WordBoard(val size: Int, val letters: List<Char>, val targets: Map<String, Set<Int>>) {
    /** Palabra cuyas celdas coinciden exactamente con la selección, si existe. */
    fun match(selection: Set<Int>): String? = targets.entries.firstOrNull { it.value == selection }?.key
}

val PALABRAS = listOf(
    "MATE", "ROSA", "SOL", "LUNA", "PAN", "TREN", "CASA", "FLOR", "MAR", "TANGO",
    "RADIO", "PAVA", "GATO", "PERRO", "BARCO", "CAFE", "PLAZA", "CAMPO", "NIDO", "VALS",
    "PATIO", "MESA", "LIBRO", "FOTO", "BARRIO", "TORTA", "HILO", "LANA", "SILLA", "VELA",
    "PARRA", "HORNO", "PLATO", "TRIGO", "MIEL", "OLIVO", "CARTA", "NUBE", "PALOMA", "ABUELO",
)

fun wordBoard(level: Int, random: Random = Random): WordBoard {
    val size = level.coerceIn(1, 3) + 6        // 7, 8, 9
    val count = level.coerceIn(1, 3) + 2       // 3, 4, 5 palabras
    val words = PALABRAS.filter { it.length <= size }.shuffled(random).take(count)
    val grid = MutableList(size * size) { ' ' }
    val rows = (0 until size).shuffled(random)
    val targets = LinkedHashMap<String, Set<Int>>()
    words.forEachIndexed { i, word ->
        val row = rows[i]
        val start = random.nextInt(size - word.length + 1)
        val cells = word.indices.map { row * size + start + it }
        cells.forEachIndexed { k, cell -> grid[cell] = word[k] }
        targets[word] = cells.toSet()
    }
    // Relleno sin vocales para que no aparezcan palabras "falsas" que confundan.
    val relleno = "BCDFGHJKLMNPQRSTVXYZ"
    for (i in grid.indices) if (grid[i] == ' ') grid[i] = relleno[random.nextInt(relleno.length)]
    return WordBoard(size, grid, targets)
}
