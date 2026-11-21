package fr.comparateur.llm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

import fr.comparateur.llm.domaine.ModeleLlm;

/** Coût estimé d'un appel à partir des tokens et de la grille de prix configurée. */
@Component
public class CalculateurCout {

    private static final BigDecimal UN_MILLION = BigDecimal.valueOf(1_000_000);

    public BigDecimal coutUsd(ModeleLlm m, long tokensEntree, long tokensSortie) {
        boolean longContexte = m.seuilLongContexte() != null && tokensEntree > m.seuilLongContexte();
        BigDecimal prixEntree = longContexte ? m.prixEntreeLong() : m.prixEntree();
        BigDecimal prixSortie = longContexte ? m.prixSortieLong() : m.prixSortie();

        return prixEntree.multiply(BigDecimal.valueOf(tokensEntree))
                .add(prixSortie.multiply(BigDecimal.valueOf(tokensSortie)))
                .divide(UN_MILLION, 6, RoundingMode.HALF_UP);
    }
}
