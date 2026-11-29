// Image 1 = the user's photo, image 2 = the scene template.
export function buildPrompt(_template, tweak) {
  const lines = [
    "Image 1 is a photo of a person. Image 2 is a scene template.",
    "Recreate image 2 exactly (same scene, composition, lighting and style), but replace its main subject with the person from image 1.",
    "Keep the person's face, skin tone, hair and age exactly the same and clearly recognizable.",
    "Keep the result fully clothed and family-friendly. Do not add any text.",
  ];
  if (tweak) lines.push(`Extra change requested by the user: ${tweak}`);
  return lines.join(" ");
}
