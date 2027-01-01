package dev.jace.betterpolyplus;

/** Added to every screen: how far it was moved in to sit in a lobby panel under the bar, in GUI pixels. */
public interface MenuInset {
    /** Room taken by the bar above the panel. Zero when the screen keeps the whole window. */
    int betterpolyplus$top();

    /** Room left beside and below the panel. */
    int betterpolyplus$margin();

    void betterpolyplus$setInset(int top, int margin);
}
