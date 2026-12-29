package br.com.wdc.petshop.domain.customer;

import java.util.List;
import java.util.Map;

/**
 * The chain's CEP directory (the TypeScript pet shop's {@code cep.ts}): each unit's city has a range of CEPs, and a CEP
 * in a range has a street and a district, drawn from the CEP itself, the same each time. A CEP outside the ranges is
 * unknown. The seed draws its customers' addresses from it; the CEP lookup answers with it.
 */
public final class CepDirectory {

    /** A unit's range of CEPs (by their first five digits, both ends in), its area code, city and state. */
    public record Range(long unitId, int from, int to, String ddd, String city, String state) {
    }

    /**
     * The address of a CEP.
     *
     * @param cep    its eight digits
     * @param unitId the chain's unit in its city
     */
    public record Address(String cep, String street, String district, String city, String state, long unitId) {
    }

    /** The ranges, in the units' order. */
    public static final List<Range> RANGES = List.of(
            new Range(1L, 1000, 5999, "11", "São Paulo", "SP"),
            new Range(2L, 13000, 13139, "19", "Campinas", "SP"),
            new Range(3L, 80000, 82999, "41", "Curitiba", "PR"),
            new Range(4L, 30000, 31999, "31", "Belo Horizonte", "MG"));

    /** Each unit's districts. */
    public static final Map<Long, List<String>> DISTRICTS = Map.ofEntries(
            Map.entry(1L,
                    List.of("Vila Mariana", "Pinheiros", "Moema", "Perdizes", "Tatuapé", "Santana", "Butantã",
                            "Ipiranga", "Lapa", "Saúde")),
            Map.entry(2L,
                    List.of("Cambuí", "Taquaral", "Barão Geraldo", "Castelo", "Guanabara", "Bonfim", "Botafogo",
                            "Nova Campinas")),
            Map.entry(3L,
                    List.of("Batel", "Água Verde", "Bigorrilho", "Portão", "Juvevê", "Cabral", "Mercês",
                            "Santa Felicidade", "Boa Vista")),
            Map.entry(4L, List.of("Savassi", "Funcionários", "Lourdes", "Pampulha", "Buritis", "Sion", "Santo Antônio",
                    "Floresta", "Gutierrez")));

    /** The streets. */
    public static final List<String> STREETS = List.of(
            "Rua das Acácias",
            "Rua dos Ipês",
            "Avenida das Palmeiras",
            "Rua Sete de Setembro",
            "Rua XV de Novembro",
            "Rua Tiradentes",
            "Avenida Brasil",
            "Rua da Paz",
            "Rua das Flores",
            "Rua do Comércio",
            "Alameda dos Anjos",
            "Rua Santos Dumont",
            "Rua Rui Barbosa",
            "Avenida Getúlio Vargas",
            "Rua Marechal Deodoro",
            "Rua José Bonifácio",
            "Rua Monteiro Lobato",
            "Rua Cecília Meireles",
            "Rua Machado de Assis",
            "Rua Carlos Gomes",
            "Rua dos Girassóis",
            "Rua das Hortênsias",
            "Avenida dos Bandeirantes",
            "Rua São José",
            "Rua Santa Rita",
            "Rua do Sol",
            "Rua da Aurora",
            "Travessa dos Pássaros",
            "Rua das Laranjeiras",
            "Rua dos Jacarandás",
            "Rua Anita Garibaldi",
            "Rua Dom Pedro II",
            "Avenida Independência",
            "Rua Barão do Rio Branco",
            "Rua Visconde de Mauá",
            "Rua Padre Anchieta",
            "Rua Bela Vista",
            "Rua Boa Esperança",
            "Rua Primavera",
            "Rua Esmeralda");

    private CepDirectory() {
    }

    /** The range of {@code unitId}; {@code null} for a unit with none. */
    public static Range rangeOf(long unitId) {
        for (var range : RANGES) {
            if (range.unitId() == unitId) {
                return range;
            }
        }
        return null;
    }

    /** The address of {@code cep} (its digits; anything else is dropped); {@code null} when it is unknown. */
    public static Address find(String cep) {
        var digits = cep == null ? "" : cep.replaceAll("\\D", "");
        if (digits.length() != 8) {
            return null;
        }
        var prefix = Integer.parseInt(digits.substring(0, 5));
        for (var range : RANGES) {
            if (prefix < range.from() || prefix > range.to()) {
                continue;
            }
            var districts = DISTRICTS.get(range.unitId());
            var hash = Integer.toUnsignedLong(hashText(digits));
            return new Address(digits, STREETS.get((int) (hash % STREETS.size())), districts.get(Math.floorDiv(prefix,
                    7) % districts.size()), range.city(), range.state(), range.unitId());
        }
        return null;
    }

    /** The 32-bit FNV-1a hash of a text, over its UTF-16 code units, as the TypeScript pet shop's {@code hashText}. */
    public static int hashText(String text) {
        var hash = 0x811c9dc5;
        for (var i = 0; i < text.length(); i++) {
            hash ^= text.charAt(i);
            hash *= 0x01000193;
        }
        return hash;
    }
}
