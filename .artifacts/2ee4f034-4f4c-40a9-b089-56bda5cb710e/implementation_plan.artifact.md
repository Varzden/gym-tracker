# Implementation Plan - Premium Minimalist Gym Tracker Icon

Refine the GymTracker app icon to a more "premium" and detailed minimalist design, moving away from basic rectangles to a more sophisticated vector composition.

## Proposed Design Improvements

### 🏋️ Refined Dumbbell Geometry
- **Hexagonal Weights:** Replace the rectangular plates with stylized hexagonal shapes, which are more iconic for gym equipment.
- **Tapered Bar:** The central bar will have subtle tapering and "grip" markings (knurling) in the center.
- **Dynamic Perspective:** Adjust the angles to create a more three-dimensional feel while remaining flat.

### ✨ Advanced Visual Effects
- **Gradients:** Use `<gradient>` tags to simulate 3D lighting and a "neon glow" effect, rather than flat colors.
- **Layered Depth:** Add a "rim light" effect on the edges of the weights to make them pop against the dark background.
- **Subtle Glow:** Implement a faint halo/glow behind the neon-lime elements to enhance the "neon" look.

## Proposed Changes

### [Resources]

#### [MODIFY] [ic_launcher_foreground.xml](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/res/drawable/ic_launcher_foreground.xml)
- Completely rewrite the vector paths to implement the hexagonal design and gradients.
- Introduce `aapt:attr` for complex fills.

## Verification Plan

### Manual Verification
- Review the new design in the Android Studio Layout Editor / Resource Manager.
- Deploy to an emulator to verify visibility and "premium" feel on various backgrounds.
