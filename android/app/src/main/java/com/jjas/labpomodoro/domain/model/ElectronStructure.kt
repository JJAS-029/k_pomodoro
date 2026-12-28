package com.jjas.labpomodoro.domain.model

/**
 * Un subnivel ocupado: capa [n] (1 = K), tipo [l] (0 = s, 1 = p, 2 = d, 3 = f) y cuántos
 * electrones tiene.
 */
data class Subshell(val n: Int, val l: Int, val electrons: Int) {
    /** Cuántos orbitales distintos ocupa: uno por electrón hasta llenarlos (regla de Hund). */
    val occupiedOrbitals: Int get() = minOf(electrons, 2 * l + 1)

    /** "5d", "2p"… */
    val label: String get() = "$n${"spdf"[l]}"
}

/**
 * Estructura electrónica de cada elemento, a partir de su configuración real de PubChem
 * ([ElementPropertiesTable]), con sus excepciones (Cr, Cu, Pd, Au…). Para los superpesados es la
 * configuración teórica.
 */
object ElectronStructure {

    /** Núcleos de gas noble con que se abrevian las configuraciones: "[Xe]6s1 4f14 5d10". */
    private val cores = mapOf("He" to 2, "Ne" to 10, "Ar" to 18, "Kr" to 36, "Xe" to 54, "Rn" to 86)

    private val term = Regex("""(\d)([spdf])(\d+)""")
    private val coreTerm = Regex("""^\[(\w+)]""")

    /**
     * Los 118 de una vez, en orden (los núcleos de gas noble siempre van antes). `lazy` es seguro
     * entre hilos: nadie ve una lista a medio armar.
     */
    private val all: List<List<Subshell>> by lazy {
        val out = ArrayList<List<Subshell>>(PeriodicTable.SIZE)
        for (z in 1..PeriodicTable.SIZE) {
            val config = ElementPropertiesTable.of(z).electronConfiguration.trim()
            val core = coreTerm.find(config)
            val inner = core?.let { out[cores.getValue(it.groupValues[1]) - 1] }.orEmpty()
            val own = term.findAll(config.removePrefix(core?.value.orEmpty())).map {
                Subshell(it.groupValues[1].toInt(), "spdf".indexOf(it.groupValues[2]), it.groupValues[3].toInt())
            }
            out += inner + own
        }
        out
    }

    /** Todos los subniveles ocupados, con el núcleo de gas noble desplegado. */
    fun subshells(atomicNumber: Int): List<Subshell> {
        require(atomicNumber in 1..PeriodicTable.SIZE) { "Número atómico fuera de la tabla: $atomicNumber" }
        return all[atomicNumber - 1]
    }

    /** Electrones por capa, de la más interna a la externa: el oro da 2, 8, 18, 32, 18, 1. */
    fun shells(atomicNumber: Int): List<Int> {
        val subs = subshells(atomicNumber)
        return (1..subs.maxOf { it.n }).map { n -> subs.filter { it.n == n }.sumOf { it.electrons } }
    }

    /** Orden ideal de llenado (Aufbau): 1s, 2s, 2p, 3s, 3p, 4s, 3d… */
    private val aufbau = listOf(
        1 to 0, 2 to 0, 2 to 1, 3 to 0, 3 to 1, 4 to 0, 3 to 2, 4 to 1, 5 to 0, 4 to 2, 5 to 1, 6 to 0,
        4 to 3, 5 to 2, 6 to 1, 7 to 0, 5 to 3, 6 to 2, 7 to 1,
    )

    /**
     * El subnivel que se dibuja en la nube cuántica: el del bloque del elemento (el último que se
     * llena en el orden ideal), con los electrones que de verdad tiene. El uranio da 5f³, el oro
     * 5d¹⁰ y el cobre 3d¹⁰. Si en la configuración real ese subnivel está vacío (lantano: 5d¹ en
     * vez de 4f¹; torio: 6d² en vez de 5f²), el último según Madelung (menor n + l primero; a igual
     * suma, menor n).
     */
    fun valence(atomicNumber: Int): Subshell {
        val subs = subshells(atomicNumber)
        var left = atomicNumber
        val block = aufbau.first { (n, l) -> left -= 2 * (2 * l + 1); left <= 0 }
        return subs.firstOrNull { it.n == block.first && it.l == block.second }
            ?: subs.maxWith(compareBy<Subshell>({ it.n + it.l }, { it.n }))
    }
}
