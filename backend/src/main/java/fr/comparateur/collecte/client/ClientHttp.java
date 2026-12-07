package fr.comparateur.collecte.client;

import java.net.URI;
import java.util.Optional;

/** Accès au web, isolé derrière une interface : les tests le remplacent par une doublure, sans réseau. */
public interface ClientHttp {

    /** Télécharge un document ; lève {@link TelechargementException} si le site répond en erreur ou si c'est trop gros. */
    Document telecharger(URI url);

    /** Le robots.txt du site, vide s'il n'existe pas (erreur 4xx) ; exception si le serveur est en erreur (5xx). */
    Optional<String> robotsTxt(URI site);

    /** @param typeContenu en-tête Content-Type renvoyé par le site (ex. application/pdf), peut être null */
    record Document(byte[] contenu, String typeContenu) {}
}
