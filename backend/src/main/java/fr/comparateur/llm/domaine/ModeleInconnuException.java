package fr.comparateur.llm.domaine;

import java.util.Collection;

import fr.comparateur.commun.erreur.RequeteInvalideException;

public class ModeleInconnuException extends RequeteInvalideException {

    public ModeleInconnuException(String cle, Collection<String> disponibles) {
        super("Modèle inconnu : " + cle + ". Disponibles : " + disponibles);
    }
}
