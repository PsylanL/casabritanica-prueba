const LADO_MAXIMO = 2000;

/** Achica las fotos grandes del celular: viajan más rápido y se leen igual. Un PDF pasa sin cambios. */
export async function reducirFoto(archivo: File): Promise<Blob> {
  if (!archivo.type.startsWith('image/')) {
    return archivo;
  }
  try {
    const foto = await createImageBitmap(archivo);
    const escala = LADO_MAXIMO / Math.max(foto.width, foto.height);
    if (escala >= 1) {
      return archivo;
    }
    const lienzo = document.createElement('canvas');
    lienzo.width = Math.round(foto.width * escala);
    lienzo.height = Math.round(foto.height * escala);
    lienzo.getContext('2d')!.drawImage(foto, 0, 0, lienzo.width, lienzo.height);
    const reducida = await new Promise<Blob | null>((listo) =>
      lienzo.toBlob(listo, 'image/jpeg', 0.88),
    );
    return reducida ?? archivo;
  } catch {
    // Si el navegador no puede abrir la foto, se envía como está y el servidor responde.
    return archivo;
  }
}
