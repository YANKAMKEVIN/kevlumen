package dev.kevin.kevlumen.presentation.game

/** Gestes du plateau, déjà traduits en cases et en piles par l'interface. */
@Suppress("TooManyFunctions")
interface BoardActions {
    /** Rayons affichés et état des cristaux, lus à chaque image. */
    val scene: BoardScene

    fun pickFromTray(slot: Int): Boolean

    fun liftFromBoard(i: Int): Boolean

    fun hover(i: Int)

    fun drop(i: Int)

    fun cancelDrag()

    fun selectSlot(slot: Int)

    fun tapCell(i: Int)

    fun takeBack(i: Int)

    /** Avance l'affichage de [dt] secondes. */
    fun tick(dt: Double)

    /** Cases dont la pièce vient de réapparaître (annulation), à faire rebondir ; vidé à la lecture. */
    fun takePops(): List<Int>

    /** Cases touchées dont la pièce ne tourne pas, à faire reculer ; vidé à la lecture. */
    fun takeBumps(): List<Int>
}

/** Plateau inerte (aperçus). */
class StillBoard(
    override val scene: BoardScene = BoardScene(),
) : BoardActions {
    override fun pickFromTray(slot: Int) = false

    override fun liftFromBoard(i: Int) = false

    override fun hover(i: Int) = Unit

    override fun drop(i: Int) = Unit

    override fun cancelDrag() = Unit

    override fun selectSlot(slot: Int) = Unit

    override fun tapCell(i: Int) = Unit

    override fun takeBack(i: Int) = Unit

    override fun tick(dt: Double) = Unit

    override fun takePops(): List<Int> = emptyList()

    override fun takeBumps(): List<Int> = emptyList()
}
