
package com.healthnow.service;

import com.google.cloud.storage.Blob;
import com.google.firebase.cloud.StorageClient;

import java.io.IOException;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnProperty(
    name = "firebase.enabled",
    havingValue = "true"
)
public class FirebaseStorageService {

    private static final long TAMANO_MAXIMO = 5 * 1024 * 1024;

    public String subirFoto(MultipartFile foto) throws IOException {

        if (foto == null || foto.isEmpty()) {
            throw new IllegalArgumentException(
                "Debe seleccionar una imagen."
            );
        }

        if (foto.getSize() > TAMANO_MAXIMO) {
            throw new IllegalArgumentException(
                "La imagen no puede superar los 5 MB."
            );
        }

        String tipoContenido = foto.getContentType();

        if (tipoContenido == null
                || !tipoContenido.matches("image/(jpeg|png|webp)")) {
            throw new IllegalArgumentException(
                "La imagen debe ser JPG, PNG o WEBP."
            );
        }

        String extension = obtenerExtension(tipoContenido);

        String nombreArchivo = "fotos-perfil/"
                + UUID.randomUUID() + "." + extension;

        Blob archivo = StorageClient.getInstance()
                .bucket()
                .create(
                    nombreArchivo,
                    foto.getInputStream(),
                    tipoContenido
                );

        return archivo.getName();
    }

    private String obtenerExtension(String tipoContenido) {

        switch (tipoContenido) {
            case "image/jpeg":
                return "jpg";
            case "image/png":
                return "png";
            case "image/webp":
                return "webp";
            default:
                throw new IllegalArgumentException(
                    "El formato de imagen no es válido."
                );
        }
    }
}

