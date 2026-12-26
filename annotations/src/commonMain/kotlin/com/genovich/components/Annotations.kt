package com.genovich.components

/**
 * Marks a class that is a node of a diagram in [Visual IDE](https://github.com/lynnfield/visual-ide).
 * Read from the source code only, so it adds nothing to the compiled app.
 *
 * @property label the name shown on the node, if it isn't the name of the class
 * @property category the group the node belongs to
 * */
@Retention(AnnotationRetention.SOURCE)
@Target(AnnotationTarget.CLASS)
annotation class Node(val label: String = "", val category: String = "")

/**
 * Marks a class whose body Visual IDE has generated from a diagram.
 * Read from the source code only, so it adds nothing to the compiled app.
 *
 * @property version the version of the generated format
 * @property checksum the hash of the generated body, to notice that it was edited by hand
 * @property layout how the diagram is laid out, if that was changed by hand
 * */
@Retention(AnnotationRetention.SOURCE)
@Target(AnnotationTarget.CLASS)
annotation class Diagram(val version: Int = 1, val checksum: String = "", val layout: String = "")
