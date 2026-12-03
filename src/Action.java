enum Action {
    NORTH(0, -1), SOUTH(0, 1), EAST(1, 0), WEST(-1, 0), STAY(0, 0);

    static final Action[] ALL = values();
    static final int COUNT = ALL.length;
    final int dx;
    final int dy;

    Action(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }
}
