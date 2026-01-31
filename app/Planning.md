# Create a sketch application for KIDS

## Application version 1.0
1. Able to sketch 
2. Able to change brush stroke size
3. Able to Choose colors from swatch/pallet
4. ability to save the sketch as image
5. sketch area should be te full screen
6. Floating menu for saving should be in top and color choosing is on the right,which can be hidden
7. Ability to import a pdf for coloring

## Application version 2.0
1. Ability to choose multiple colors using swatch
2. Availability of bucket fill brush also add sound effect for that also.
3. Ability to load a Photo and create outline out of it so that it can be painted, place the button in the top menu
4. Bug; when saving the sketch the lower half screen is not saved. make sure the entire full screen is saved in the same resolution.

## Color swatch
1. Change the paint brush icon and paint bucket icon to appropriate icons
2. instead of showing different colors, show a color chooser so that any color can be chosen
3. Show a swatch of 10 colors(empty colors initially).
4. once we choose specific color in the chooser, it should be updated in the selected Swatch box.
5. swatch can be any time selected and update the color from the chooser. 
6. persist te swatch color through out the application.

## Bugs
1. Color selection is not intuitive. Make sure color is natural. instead of a slider. try using this library `skydoves/colorpickerview`
2. Also the color pallet is colliding with the top menu change brush size, Move the brush size control to the color palette side menu itself
3. Color marked in the swatches are not saved.