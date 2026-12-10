package br.com.novexa.erp.dto;

import java.time.Instant;
import java.util.List;

public record CatalogoPublicoGaleriaDTO(
        String productRef,
        Link primary,
        List<ImagemComplementar> gallery,
        Instant expiresAt) {
    public record Link(String url, Instant expiresAt) { }
    public record ImagemComplementar(String url, int position, Instant expiresAt) { }
}
