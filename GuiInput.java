package dev.wrench.gui;

/** Mouse state for one frame. The GUI polls GLFW itself so it does not depend on Screen input signatures. */
final class GuiInput {
    int mx;
    int my;
    boolean left;
    boolean right;
    boolean middle;
    boolean leftPressed;
    boolean rightPressed;
    boolean middlePressed;

    boolean inside(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
