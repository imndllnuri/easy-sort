package com.easysort.core.desk;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fill a small grid with all the pieces. The pieces are cut out of a full grid, so
 * there is always a way.
 *
 * <p>A piece's shape is 16 bits: a 4x4 box read row by row, pushed to its top left.
 */
public final class ChestPacking implements Puzzle {

	public static final int BOX = 4;
	public static final int MAX_PIECES = 8;
	public static final int MAX_CELLS = 25;

	public static final int SELECT = 0;
	public static final int ROTATE = 8;
	public static final int CELL = 16;

	// Where the view keeps each thing.
	public static final int VIEW_WIDTH = 0;
	public static final int VIEW_HEIGHT = 1;
	public static final int VIEW_SELECTED = 2;
	public static final int VIEW_PIECES = 3;
	public static final int VIEW_BOARD = 4;
	public static final int VIEW_SHAPES = VIEW_BOARD + MAX_CELLS;

	private final int width;
	private final int height;
	private final int[] board;
	private final List<Integer> shapes = new ArrayList<>();
	private final List<List<Integer>> solution = new ArrayList<>();
	private int selected;
	private int movesLeft;

	/** @param spare how many more placements than there are pieces */
	public ChestPacking(int width, int height, int spare, Random random) {
		this.width = width;
		this.height = height;
		this.board = new int[width * height];
		while (!cut(random)) {
			solution.clear();
		}
		for (List<Integer> piece : solution) {
			int shape = shape(piece);
			for (int turns = random.nextInt(4); turns > 0; turns--) {
				shape = rotate(shape);
			}
			shapes.add(shape);
		}
		this.movesLeft = shapes.size() + spare;
	}

	/** Cuts the grid into pieces of 2 to 5 cells; false to try again. */
	private boolean cut(Random random) {
		int[] owner = new int[width * height];
		for (int start = 0; start < owner.length; start++) {
			if (owner[start] != 0) {
				continue;
			}
			List<Integer> piece = new ArrayList<>(List.of(start));
			owner[start] = solution.size() + 1;
			int wanted = 3 + random.nextInt(2);
			while (piece.size() < wanted) {
				List<Integer> next = new ArrayList<>();
				for (int cell : piece) {
					for (int neighbour : neighbours(cell)) {
						if (owner[neighbour] == 0) {
							next.add(neighbour);
						}
					}
				}
				if (next.isEmpty()) {
					break;
				}
				int chosen = next.get(random.nextInt(next.size()));
				owner[chosen] = solution.size() + 1;
				piece.add(chosen);
			}
			solution.add(piece);
		}
		return solution.size() <= MAX_PIECES && solution.stream().allMatch(piece -> piece.size() >= 2 && fitsBox(piece));
	}

	private List<Integer> neighbours(int cell) {
		List<Integer> result = new ArrayList<>(4);
		int column = cell % width;
		if (column > 0) {
			result.add(cell - 1);
		}
		if (column < width - 1) {
			result.add(cell + 1);
		}
		if (cell >= width) {
			result.add(cell - width);
		}
		if (cell + width < width * height) {
			result.add(cell + width);
		}
		return result;
	}

	private boolean fitsBox(List<Integer> piece) {
		int columns = piece.stream().mapToInt(cell -> cell % width).max().orElse(0)
				- piece.stream().mapToInt(cell -> cell % width).min().orElse(0);
		int rows = piece.stream().mapToInt(cell -> cell / width).max().orElse(0)
				- piece.stream().mapToInt(cell -> cell / width).min().orElse(0);
		return columns < BOX && rows < BOX;
	}

	private int shape(List<Integer> piece) {
		int left = piece.stream().mapToInt(cell -> cell % width).min().orElse(0);
		int top = piece.stream().mapToInt(cell -> cell / width).min().orElse(0);
		int shape = 0;
		for (int cell : piece) {
			shape |= 1 << (cell / width - top) * BOX + cell % width - left;
		}
		return shape;
	}

	/** A quarter turn, pushed back to the top left. */
	static int rotate(int shape) {
		int turned = 0;
		for (int bit = 0; bit < BOX * BOX; bit++) {
			if ((shape & 1 << bit) != 0) {
				turned |= 1 << bit % BOX * BOX + BOX - 1 - bit / BOX;
			}
		}
		while ((turned & 0x1111) == 0) {
			turned >>= 1;
		}
		while ((turned & 0x000F) == 0) {
			turned >>= BOX;
		}
		return turned;
	}

	/**
	 * The board cells a shape covers when its first square, reading row by row, is put
	 * on {@code cell}; empty when it would stick out of the board.
	 */
	public static int[] cells(int shape, int cell, int width, int height) {
		int first = Integer.numberOfTrailingZeros(shape);
		int[] result = new int[Integer.bitCount(shape)];
		int count = 0;
		for (int bit = 0; bit < BOX * BOX; bit++) {
			if ((shape & 1 << bit) == 0) {
				continue;
			}
			int column = cell % width + bit % BOX - first % BOX;
			int row = cell / width + bit / BOX - first / BOX;
			if (column < 0 || column >= width || row < 0 || row >= height) {
				return new int[0];
			}
			result[count++] = row * width + column;
		}
		return result;
	}

	@Override
	public boolean act(int action) {
		if (won() || lost()) {
			return false;
		}
		if (action >= SELECT && action < SELECT + shapes.size()) {
			if (placed(action - SELECT)) {
				return false;
			}
			selected = action - SELECT;
			return true;
		}
		if (action == ROTATE && selected >= 0) {
			shapes.set(selected, rotate(shapes.get(selected)));
			return true;
		}
		if (action < CELL || action >= CELL + board.length) {
			return false;
		}
		int cell = action - CELL;
		if (board[cell] != 0) {
			return takeBack(board[cell] - 1);
		}
		return place(cell);
	}

	private boolean takeBack(int piece) {
		for (int i = 0; i < board.length; i++) {
			if (board[i] == piece + 1) {
				board[i] = 0;
			}
		}
		selected = piece;
		return true;
	}

	private boolean place(int cell) {
		if (selected < 0) {
			return false;
		}
		int[] covered = cells(shapes.get(selected), cell, width, height);
		for (int each : covered) {
			if (board[each] != 0) {
				return false;
			}
		}
		if (covered.length == 0) {
			return false;
		}
		for (int each : covered) {
			board[each] = selected + 1;
		}
		movesLeft--;
		selected = -1;
		for (int piece = 0; piece < shapes.size() && selected < 0; piece++) {
			if (!placed(piece)) {
				selected = piece;
			}
		}
		return true;
	}

	private boolean placed(int piece) {
		for (int cell : board) {
			if (cell == piece + 1) {
				return true;
			}
		}
		return false;
	}

	/** The cells of each piece in the grid they were cut from, for tests. */
	List<List<Integer>> solution() {
		return solution;
	}

	int shapeOf(int piece) {
		return shapes.get(piece);
	}

	@Override
	public boolean won() {
		for (int cell : board) {
			if (cell == 0) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean lost() {
		return movesLeft <= 0 && !won();
	}

	@Override
	public void addMoves(int extra) {
		movesLeft += extra;
	}

	@Override
	public int movesLeft() {
		return movesLeft;
	}

	@Override
	public void view(int[] out) {
		out[VIEW_WIDTH] = width;
		out[VIEW_HEIGHT] = height;
		// One more than the piece, so that 0 means none.
		out[VIEW_SELECTED] = selected + 1;
		out[VIEW_PIECES] = shapes.size();
		System.arraycopy(board, 0, out, VIEW_BOARD, board.length);
		for (int piece = 0; piece < shapes.size(); piece++) {
			out[VIEW_SHAPES + piece] = shapes.get(piece);
		}
	}
}
