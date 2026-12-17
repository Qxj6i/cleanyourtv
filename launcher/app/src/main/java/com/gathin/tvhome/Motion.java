package com.gathin.tvhome;

import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/** Reduced motion (config.xml reduced_motion): the one spring and the one time limit every animation uses then. */
final class Motion {

    /** The longest any reduced-motion animation runs, in milliseconds. */
    static final int REDUCED_MS = 90;

    /** Normal D-pad focus feedback: fast enough to feel direct, long enough to remain visually continuous. */
    static final int FOCUS_ENTER_MS = 140;
    /** Release the previous tile a little faster than the new tile settles. */
    static final int FOCUS_EXIT_MS = 110;
    /** The focused app label follows the tile without outlasting its focus transition. */
    static final int FOCUS_LABEL_MS = 120;
    /** Advanced banner scaling is a secondary effect and must not lag behind focus. */
    static final int ADVANCED_BANNER_MS = 140;
    /** Cinematic shelf entry: restrained and short so D-pad focus never waits on decoration. */
    static final int HERO_ENTER_MS = 180;
    /** The shelf label leaves quickly before the next focused app is shown. */
    static final int HERO_SWAP_OUT_MS = 100;
    /** The new shelf label settles without a long crossfade. */
    static final int HERO_SWAP_IN_MS = 140;
    /** Artwork crossfades are brief; repeated focus changes retarget from the current frame. */
    static final int HERO_ART_FADE_MS = 160;
    /** Ambient tint and opacity changes stay below the 300 ms UI budget. */
    static final int AMBIENT_FADE_MS = 160;
    static final int AMBIENT_DIP_MS = 100;
    static final int AMBIENT_SETTLE_MS = 140;
    static final int AMBIENT_COLOR_MS = 180;

    /** Critically damped (no bounce) and stiff enough that any move, even across the screen, settles in 5 frames. */
    static final float REDUCED_STIFFNESS = 15000f;
    /** The spring stops once it is within this many pixels of its target. */
    static final float REDUCED_MIN_CHANGE = 2f;

    private Motion() {
    }

    static void reduce(SpringAnimation spring) {
        spring.setSpring(new SpringForce().setStiffness(REDUCED_STIFFNESS).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY));
        spring.setMinimumVisibleChange(REDUCED_MIN_CHANGE);
    }
}
