# 0008. A campaign's audience is a criterion over the customers

- **Date:** 2026-12-28
- **Status:** Accepted

## Context

The port kept the TypeScript pet shop's audience as it was: a text, `species=dog;unit=3;marketing=1;situation=inactive`,
in a column `AUDIENCE_FILTER VARCHAR(200)`, and as a string in the actions' contract. That format was read in five
places, each by rules of its own:

- the domain's `CampaignAudience.parse`, for the seed;
- the actions' resolver of the recipients;
- the editor's presenter, which read it into the form and wrote it back;
- the list's view, which put it into words;
- the contract itself, which carried it in four structures.

So a unit `1234567` or a species the code did not know was taken by one layer and silently dropped by another. The
database could not check it either: a species and a unit were in it with no foreign key. And the recipients were
worked out by fetching every customer of the filter, then every pet of the species, and crossing the two in memory.

## Decision

- **The audience is a value of the domain:** `CampaignAudience(speciesId, unitId, marketing, situation)`, each part
  narrowing who it reaches, none of them set reaching every customer (`EVERYONE`).
  - The customers it reaches are a criterion over them: `customers()` is a `CustomerCriteria`. The criteria gained
    `petSpeciesId` (who has a pet of the species, an `EXISTS` in SQL). Counting, sampling and fixing the recipients
    are each one query.
  - `includes(...)` is the same rule over a customer's own values, for the seed, whose customers are not in the
    database yet. A test checks that the two choose the same customers.
- **The database keeps it in columns** (`Migration0011CampaignAudience`): `AUDIENCE_SPECIES_ID` and
  `AUDIENCE_UNIT_ID` by foreign key, `AUDIENCE_MARKETING`, and `AUDIENCE_SITUATION` with a `CHECK`. The migration
  carries the campaigns already written over, then drops the text. The entity has the four fields; the species and the
  unit are relations, as every other key is (`Customer.unit`).
- **The contract carries a structure,** `CampaignStructs.Audience`, in the campaign's summary, row and fields.
  - An audience of a species, a unit or a situation the pet shop does not have is refused (`INVALID_AUDIENCE`), in
    one place (`AuxAudienceReader`), not left out.
  - Counting an audience is an action of no campaign: `CampaignAudienceCount`, `POST /campaigns/audience`, the
    audience in its body. It was `CampaignAudience`, under a campaign, which it only needed to read that campaign's
    audience when none was sent. Its name was also the domain value's.
- **The presentation and the view take the structure:** the editor fills its form from it and builds it back, and
  the list hands it to the view as `AudienceItem`, which the view puts into words.
- **The TypeScript seed's texts stay the seed's input:** `SeedCampaigns.audienceOf` reads them, the one reader of
  that format left. The golden file still compares them with the TypeScript seed's.

## Consequences

- No layer reads a format of another. The database refuses a species or a unit it does not have, and the action says
  so before it does.
- The editor still asks to save a draft before counting its audience, as the TypeScript pet shop does. That is the
  screen's choice now; the action would count a campaign not saved yet.
- The OpenAPI and the TypeScript contract changed: `audienceFilter` became `audience`, and the count's path and name
  changed. The pet shop has no other client of them.

## Alternatives considered

- **Keep the text, with one parser and one writer in the domain.** Smaller, with no migration. But the database would
  still take any text, with no foreign keys, and the text would still be the contract's.
- **Keep the count under a campaign, with an optional body.** The framework's action bodies are required, and a
  wrapper only to allow "none" would carry the old ambiguity on: the audience to count would come from two places.
