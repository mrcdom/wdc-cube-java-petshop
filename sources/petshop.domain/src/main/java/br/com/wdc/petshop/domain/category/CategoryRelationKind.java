package br.com.wdc.petshop.domain.category;

/** How a category relates to another in the catalog's ontology. */
public enum CategoryRelationKind {
    /** A kind of the other ("cat treats" is a "treats"). */
    IS_A,
    /** Goes with the other ("collars" with "leashes"). */
    COMPATIBLE_WITH
}
