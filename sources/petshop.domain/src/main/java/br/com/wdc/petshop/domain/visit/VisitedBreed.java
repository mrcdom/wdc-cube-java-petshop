package br.com.wdc.petshop.domain.visit;

/** How many different pets of a breed the visits saw ({@link VisitRepository#visitedPetsByBreed}). */
public record VisitedBreed(long breedId, long pets) {
}
