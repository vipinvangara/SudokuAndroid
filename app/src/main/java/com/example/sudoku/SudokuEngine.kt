package com.example.sudoku

import kotlin.random.Random

object SudokuEngine {

    /**
     * Represents a full Sudoku board state containing the original, current, and solved configuration.
     */
    data class SudokuBoard(
        val initialBoard: List<List<Int>>,
        val solvedBoard: List<List<Int>>,
        val difficulty: String
    )

    /**
     * Represents the logical hint analysis of a specific cell.
     */
    data class LocalHintResult(
        val row: Int,
        val col: Int,
        val value: Int,
        val explanation: String
    )

    /**
     * Checks if placing [num] at ([row], [col]) causes a conflict based on current board state.
     * Ignore the cell itself if [ignoreSelf] is true.
     */
    fun checkConflict(board: List<List<Int>>, row: Int, col: Int, num: Int, ignoreSelf: Boolean = true): Boolean {
        if (num == 0) return false

        // Check horizontal row
        for (c in 0 until 9) {
            if (ignoreSelf && c == col) continue
            if (board[row][c] == num) return true
        }

        // Check vertical column
        for (r in 0 until 9) {
            if (ignoreSelf && r == row) continue
            if (board[r][col] == num) return true
        }

        // Check 3x3 grid box
        val boxRowStart = (row / 3) * 3
        val boxColStart = (col / 3) * 3
        for (r in boxRowStart until boxRowStart + 3) {
            for (c in boxColStart until boxColStart + 3) {
                if (ignoreSelf && r == row && c == col) continue
                if (board[r][c] == num) return true
            }
        }

        return false
    }

    /**
     * Determines all cell locations that currently have conflicts on the board.
     */
    fun findConflictCells(board: List<List<Int>>): Set<Pair<Int, Int>> {
        val conflicts = mutableSetOf<Pair<Int, Int>>()
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val value = board[r][c]
                if (value != 0) {
                    if (checkConflict(board, r, c, value, ignoreSelf = true)) {
                        conflicts.add(Pair(r, c))
                    }
                }
            }
        }
        return conflicts
    }

    /**
     * Validates whether a placement is mathematically correct according to the final solved board.
     */
    fun isNumberCorrect(solvedBoard: List<List<Int>>, row: Int, col: Int, num: Int): Boolean {
        return num == solvedBoard[row][col]
    }

    /**
     * Generates a unique 9x9 Sudoku board starting with a backtracking solver and erasing cells.
     */
    fun generateLocalPuzzle(difficulty: String): SudokuBoard {
        val solved = Array(9) { IntArray(9) }
        fillBoard(solved)

        val solvedList = solved.map { it.toList() }

        // Determine how many clues to keep
        val cluesToKeep = when (difficulty.lowercase()) {
            "easy" -> Random.nextInt(40, 46)
            "medium" -> Random.nextInt(32, 36)
            "hard" -> Random.nextInt(24, 28)
            "evil" -> Random.nextInt(17, 23)
            else -> 33
        }

        val initial = solved.map { it.clone() }
        var cellsToRemove = 81 - cluesToKeep

        val cellPositions = (0 until 81).shuffled(Random).toMutableList()

        while (cellsToRemove > 0 && cellPositions.isNotEmpty()) {
            val pos = cellPositions.removeAt(0)
            val r = pos / 9
            val c = pos % 9
            initial[r][c] = 0
            cellsToRemove--
        }

        val initialList = initial.map { it.toList() }

        return SudokuBoard(
            initialBoard = initialList,
            solvedBoard = solvedList,
            difficulty = difficulty
        )
    }

    private fun fillBoard(board: Array<IntArray>): Boolean {
        for (row in 0 until 9) {
            for (col in 0 until 9) {
                if (board[row][col] == 0) {
                    val numbers = (1..9).shuffled(Random)
                    for (num in numbers) {
                        if (!hasConflictInArray(board, row, col, num)) {
                            board[row][col] = num
                            if (fillBoard(board)) {
                                return true
                            }
                            board[row][col] = 0
                        }
                    }
                    return false
                }
            }
        }
        return true
    }

    private fun hasConflictInArray(board: Array<IntArray>, row: Int, col: Int, num: Int): Boolean {
        for (c in 0 until 9) {
            if (board[row][c] == num) return true
        }
        for (r in 0 until 9) {
            if (board[r][col] == num) return true
        }
        val boxRowStart = (row / 3) * 3
        val boxColStart = (col / 3) * 3
        for (r in boxRowStart until boxRowStart + 3) {
            for (c in boxColStart until boxColStart + 3) {
                if (board[r][c] == num) return true
            }
        }
        return false
    }

    /**
     * Solves a given board partially or completely. Returns solved grid or null.
     */
    fun solve(board: List<List<Int>>): List<List<Int>>? {
        val array = Array(9) { r -> IntArray(9) { c -> board[r][c] } }
        return if (fillBoard(array)) {
            array.map { it.toList() }
        } else {
            null
        }
    }

    private fun hasConflictInList(board: List<List<Int>>, row: Int, col: Int, num: Int): Boolean {
        for (c in 0 until 9) {
            if (c != col && board[row][c] == num) return true
        }
        for (r in 0 until 9) {
            if (r != row && board[r][col] == num) return true
        }
        val boxRowStart = (row / 3) * 3
        val boxColStart = (col / 3) * 3
        for (r in boxRowStart until boxRowStart + 3) {
            for (c in boxColStart until boxColStart + 3) {
                if ((r != row || c != col) && board[r][c] == num) return true
            }
        }
        return false
    }

    private fun getRowValues(board: List<List<Int>>, row: Int): List<Int> = board[row].filter { it != 0 }
    private fun getColValues(board: List<List<Int>>, col: Int): List<Int> = (0 until 9).map { board[it][col] }.filter { it != 0 }
    private fun getBoxValues(board: List<List<Int>>, row: Int, col: Int): List<Int> {
        val list = mutableListOf<Int>()
        val boxRowStart = (row / 3) * 3
        val boxColStart = (col / 3) * 3
        for (r in boxRowStart until boxRowStart + 3) {
            for (c in boxColStart until boxColStart + 3) {
                if (board[r][c] != 0) list.add(board[r][c])
            }
        }
        return list
    }

    /**
     * Analyzes the current grid and logically finds the next solvable cell.
     * Uses single candidate and elimination logic, with theatrical game master response descriptions.
     */
    fun getLocalHint(currentBoard: List<List<Int>>, solvedBoard: List<List<Int>>): LocalHintResult? {
        // 1. Single Candidate check:
        // A cell has exactly 1 valid digit remaining from 1..9 that doesn't conflict with any existing number in its row, col, or box.
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (currentBoard[r][c] == 0) {
                    val correctVal = solvedBoard[r][c]
                    val allowed = (1..9).filter { valCandidate ->
                        !hasConflictInList(currentBoard, r, c, valCandidate)
                    }
                    if (allowed.size == 1 && allowed[0] == correctVal) {
                        val num = allowed[0]
                        val explanation = "Let us observe the cell at Row ${r + 1}, Column ${c + 1}. Row ${r + 1} contains ${getRowValues(currentBoard, r)}, Column ${c + 1} contains ${getColValues(currentBoard, c)}, and Sector ${(r / 3) + 1}, ${(c / 3) + 1} contains ${getBoxValues(currentBoard, r, c)}. The only alignment possible for this exact node is the number $num."
                        return LocalHintResult(r, c, num, explanation)
                    }
                }
            }
        }

        // 2. Elimination check: Single Position in row
        for (digit in 1..9) {
            for (r in 0 until 9) {
                if (currentBoard[r].contains(digit)) continue
                val possibleCols = (0 until 9).filter { c ->
                    currentBoard[r][c] == 0 && !hasConflictInList(currentBoard, r, c, digit)
                }
                if (possibleCols.size == 1) {
                    val c = possibleCols[0]
                    if (solvedBoard[r][c] == digit) {
                        val explanation = "Look upon Row ${r + 1}. In this corridor, the number $digit can only be placed at Column ${c + 1} because all other cells are blocked by corresponding column or sector alignments."
                        return LocalHintResult(r, c, digit, explanation)
                    }
                }
            }
        }

        // 3. Elimination check: Single Position in column
        for (digit in 1..9) {
            for (c in 0 until 9) {
                val colValues = (0 until 9).map { currentBoard[it][c] }
                if (colValues.contains(digit)) continue
                val possibleRows = (0 until 9).filter { r ->
                    currentBoard[r][c] == 0 && !hasConflictInList(currentBoard, r, c, digit)
                }
                if (possibleRows.size == 1) {
                    val r = possibleRows[0]
                    if (solvedBoard[r][c] == digit) {
                        val explanation = "Gaze at Column ${c + 1}. In this cosmic stream, the digit $digit is excluded from all cells save for Row ${r + 1}."
                        return LocalHintResult(r, c, digit, explanation)
                    }
                }
            }
        }

        // 4. Elimination check: Single Position in 3x3 box
        for (digit in 1..9) {
            for (boxR in 0 until 3) {
                for (boxC in 0 until 3) {
                    val rStart = boxR * 3
                    val cStart = boxC * 3
                    var blockContains = false
                    for (r in rStart until rStart + 3) {
                        for (c in cStart until cStart + 3) {
                            if (currentBoard[r][c] == digit) blockContains = true
                        }
                    }
                    if (blockContains) continue

                    val possibleCells = mutableListOf<Pair<Int, Int>>()
                    for (r in rStart until rStart + 3) {
                        for (c in cStart until cStart + 3) {
                            if (currentBoard[r][c] == 0 && !hasConflictInList(currentBoard, r, c, digit)) {
                                possibleCells.add(Pair(r, c))
                            }
                        }
                    }
                    if (possibleCells.size == 1) {
                        val (r, c) = possibleCells[0]
                        if (solvedBoard[r][c] == digit) {
                            val explanation = "The 3x3 Sector at (${boxR + 1}, ${boxC + 1}) has only one place left for the constellation of $digit, locked perfectly at Row ${r + 1}, Column ${c + 1}."
                            return LocalHintResult(r, c, digit, explanation)
                        }
                    }
                }
            }
        }

        // 5. Fallback: Return any correct cell hint
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (currentBoard[r][c] == 0) {
                    val num = solvedBoard[r][c]
                    val explanation = "The stars whisper a secret. Lean inside Row ${r + 1}, Column ${c + 1} and align the mystic number $num."
                    return LocalHintResult(r, c, num, explanation)
                }
            }
        }

        return null
    }
}
