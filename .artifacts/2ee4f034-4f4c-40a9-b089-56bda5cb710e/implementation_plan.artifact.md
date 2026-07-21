# Implementation Plan - Hyper-Realistic 3D Gym Icon

Replicate the aesthetic of the provided reference image: a high-fidelity, 3D neon-lime dumbbell on a premium matte black background.

## User Review Required

> [!IMPORTANT]
> To achieve the 3D depth seen in the image, the icon will use multiple layered vector paths and complex gradients. This is a significant departure from the previous flat/minimalist designs.

## Proposed Changes

### 🎨 Visual Strategy
1.  **3D Geometry**: Move from a 45-degree flat view to a **horizontal front-on perspective** with 3D depth cues.
2.  **Rounded Shapes**: Use rounded caps and cylinders for the weights to match the "soft" 3D look of the reference.
3.  **Lighting & Shadows**:
    *   **Top-down lighting**: Bright highlights on the upper surfaces.
    *   **Ambient Occlusion**: Darker shadows between the weights and where the bar meets the plates.
    *   **Drop Shadow**: A soft shadow *under* the dumbbell on the background layer to create floating depth.
4.  **Matte Background**: Update the background with a radial gradient to simulate a soft central light source on a matte surface.

### [Resources]

#### [MODIFY] [ic_launcher_background.xml](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/res/drawable/ic_launcher_background.xml)
- Implement a subtle radial gradient (`#222222` to `#121212`) to create a "soft matte" center-lit effect.

#### [MODIFY] [ic_launcher_foreground.xml](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/res/drawable/ic_launcher_foreground.xml)
- Completely overhaul the dumbbell:
    - **Bar**: Horizontal with knurling and cylindrical shading.
    - **Plates**: Three distinct plates on each side with varying sizes and rounded edges.
    - **Layering**: Use multiple paths per plate (side view, front face, highlights) to simulate thickness.

## Verification Plan

### Manual Verification
- View in Android Studio's **Resource Manager** (check all shapes: circle, square, squircle).
- Deploy to a device to ensure the neon-lime remains vibrant but has realistic shading.
