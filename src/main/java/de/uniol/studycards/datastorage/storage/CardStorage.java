package de.uniol.studycards.datastorage.storage;

import de.uniol.studycards.gamelogic.common.OperatorType;
import de.uniol.studycards.gamelogic.domain.card.BossCard;
import de.uniol.studycards.gamelogic.domain.card.CardPhaseType;
import de.uniol.studycards.gamelogic.domain.card.PlayerCard;
import de.uniol.studycards.gamelogic.domain.effect.*;
import de.uniol.studycards.gamelogic.domain.resource.ResourceType;

import java.sql.*;
import java.util.*;

/**
 * Read-only storage for card data. Loads base card rows and attaches effects
 * and choice groups from mapping tables. The provided {@link Connection} is used
 * as-is; transaction boundaries (commit/rollback) are the caller's responsibility.
 */
public class CardStorage {

    /**
     * Loads basic player-card metadata (id, name, description, phase, energy).
     * Filters {@code card_type = 'PLAYERCARD'} and orders by {@code card_id}.
     * <p><em>Note:</em> A DB value of {@code BOTH} is mapped to
     * {@code [LECTURE, EXAM]}; {@code energy_cost} NULL is treated as 0.</p>
     *
     * @param connection open JDBC connection (not closed here)
     * @return list of basic {@link PlayerCard} instances
     * @throws SQLException if the query fails
     */
    public List<PlayerCard> loadPlayerCardsBasic(Connection connection) throws SQLException {
        String sql = """
            SELECT card_id, name, description, card_phase, energy_cost
            FROM card
            WHERE card_type = 'PLAYERCARD'
            ORDER BY card_id
        """;

        List<PlayerCard> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                PlayerCard pc = new PlayerCard();
                pc.setCardId(rs.getString("card_id"));
                pc.setCardName(rs.getString("name"));
                pc.setCardDescription(rs.getString("description"));

                String ph = rs.getString("card_phase");
                if ("BOTH".equals(ph)) {
                    pc.setCardPhaseType(new CardPhaseType[]{CardPhaseType.LECTURE, CardPhaseType.EXAM});
                } else {
                    pc.setCardPhaseType(new CardPhaseType[]{CardPhaseType.valueOf(ph)});
                }

                int ec = rs.getInt("energy_cost");
                pc.setEnergyConsumption(rs.wasNull() ? 0 : ec);

                result.add(pc);
            }
        }
        return result;
    }

    public List<BossCard> loadBossCardsBasic(Connection connection) throws SQLException {
        String sql = """
        SELECT card_id, name, description, card_phase
        FROM card
        WHERE card_type = 'BOSSCARD'
        ORDER BY card_id
    """;

        List<BossCard> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BossCard bc = new BossCard();
                bc.setCardId(rs.getString("card_id"));
                bc.setCardName(rs.getString("name"));
                bc.setCardDescription(rs.getString("description"));

                String ph = rs.getString("card_phase");
                if ("BOTH".equals(ph)) {
                    bc.setCardPhaseType(new CardPhaseType[]{CardPhaseType.LECTURE, CardPhaseType.EXAM});
                } else {
                    bc.setCardPhaseType(new CardPhaseType[]{CardPhaseType.valueOf(ph)});
                }
                result.add(bc);
            }
        }
        return result;
    }

    /** Builds a comma-separated {@code ?}-placeholder list for IN-clauses. */
    private static String placeholders(int n) { return String.join(",", Collections.nCopies(n, "?")); }

    /**
     * Loads {@link Effect} rows by ID and returns them keyed by effect_id.
     * Returns an empty map if {@code effectIds} is null/empty.
     *
     * @throws SQLException if the query fails
     */
    private Map<String, Effect> loadEffectsByIds(Connection c, List<String> effectIds) throws SQLException {
        if (effectIds == null || effectIds.isEmpty()) return Collections.emptyMap();

        String sql = """
            SELECT effect_id, resource_type, operator, amount, effect_target
            FROM effect
            WHERE effect_id IN (%s)
        """.formatted(placeholders(effectIds.size()));

        Map<String, Effect> map = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            for (String id : effectIds) ps.setString(i++, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("effect_id");
                    String resStr = rs.getString("resource_type");
                    String opStr  = rs.getString("operator");
                    int amount    = rs.getInt("amount");

                    ResourceType res = ResourceType.valueOf(resStr.trim());
                    OperatorType op  = mapOperator(opStr.trim());

                    Effect e = new Effect(res, op, amount);
                    String tgt = rs.getString("effect_target");
                    if (tgt != null && !tgt.isBlank()) {
                        e.setEffectTarget(EffectTarget.valueOf(tgt.trim()));
                    }
                    map.put(id, e);
                }
            }
        }
        return map;
    }

    /**
     * Loads effects for the given cards and attaches them in sequence order.
     * Uses {@code card_effect_map} joined with {@code effect}. Missing targets are ignored.
     *
     * @param connection open JDBC connection (not closed here)
     * @param playerCards cards to enrich; must be non-null
     * @throws SQLException if the query fails
     */
    public void loadAndAttachEffectsPlayer(Connection connection, List<PlayerCard> playerCards) throws SQLException {
        if (playerCards.isEmpty()) return;

        Map<String, PlayerCard> byId = new LinkedHashMap<>();
        for (PlayerCard pc : playerCards) byId.put(pc.getCardId(), pc);

        String sql = """
            SELECT ce.card_id,
                   ce.effect_sequence,
                   ce.effect_chance,
                   e.resource_type,
                   e.operator,
                   e.amount,
                   e.effect_target
            FROM card_effect_map ce
            JOIN effect e ON e.effect_id = ce.effect_id
            WHERE ce.card_id IN (%s)
            ORDER BY ce.card_id, ce.effect_sequence
        """.formatted(placeholders(playerCards.size()));

        Map<String, List<Effect>> temp = new HashMap<>();
        for (String id : byId.keySet()) temp.put(id, new ArrayList<>());

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            for (String id : byId.keySet()) ps.setString(i++, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cardId = rs.getString("card_id");
                    ResourceType res = ResourceType.valueOf(rs.getString("resource_type"));
                    OperatorType op = mapOperator(rs.getString("operator"));
                    if (op == null) {
                        System.out.println("[Warn] Player effect skipped (operator=SET) for card " + cardId);
                        continue;
                    }
                    int amount = rs.getInt("amount");

                    Effect e = new Effect(res, op, amount);

                    String tgt = rs.getString("effect_target");
                    if (tgt != null && !tgt.isBlank()) {
                        e.setEffectTarget(EffectTarget.valueOf(tgt.trim()));
                    }

                    temp.get(cardId).add(e);
                }
            }
        }

        for (Map.Entry<String, List<Effect>> entry : temp.entrySet()) {
            PlayerCard pc = byId.get(entry.getKey());
            List<Effect> list = entry.getValue();
            pc.setCardEffect(list.toArray(new Effect[0]));
        }
    }

    public void loadAndAttachEffectsBoss(Connection connection, List<BossCard> bossCards) throws SQLException {
        if (bossCards == null || bossCards.isEmpty()) return;

        Map<String, BossCard> byId = new LinkedHashMap<>();
        for (BossCard bc : bossCards) byId.put(bc.getCardId(), bc);

        String sql = """
            SELECT ce.card_id,
                   ce.effect_sequence,
                   e.resource_type,
                   e.operator,
                   e.amount,
                   e.effect_target
            FROM card_effect_map ce
            JOIN effect e ON e.effect_id = ce.effect_id
            WHERE ce.card_id IN (%s)
            ORDER BY ce.card_id, ce.effect_sequence
        """.formatted(placeholders(bossCards.size()));

        Map<String, List<Effect>> temp = new HashMap<>();
        for (String id : byId.keySet()) temp.put(id, new ArrayList<>());

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            for (String id : byId.keySet()) ps.setString(i++, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    final String cardId = rs.getString("card_id");

                    // --- NULL-sichere Konvertierungen ---
                    String resStr = rs.getString("resource_type");
                    if (resStr == null || resStr.isBlank()) {
                        System.out.println("[Warn] Boss effect skipped (NULL resource_type) for card " + cardId);
                        continue; // Effektzeile überspringen
                    }
                    ResourceType res;
                    try {
                        res = ResourceType.valueOf(resStr.trim());
                    } catch (IllegalArgumentException ex) {
                        System.out.println("[Warn] Boss effect skipped (unknown resource_type=" + resStr + ") for card " + cardId);
                        continue;
                    }

                    String opStr = rs.getString("operator");
                    OperatorType op = mapOperator(opStr);
                    if (op == null) {
                        System.out.println("[Warn] Boss effect skipped (operator=SET) for card " + cardId);
                        continue;
                    }

                    int amount = rs.getInt("amount");
                    if (rs.wasNull()) amount = 0;

                    Effect e = new Effect(res, op, amount);

                    String tgt = rs.getString("effect_target");
                    if (tgt != null && !tgt.isBlank()) {
                        try {
                            e.setEffectTarget(EffectTarget.valueOf(tgt.trim()));
                        } catch (IllegalArgumentException ex) {
                            System.out.println("[Warn] Unknown effect_target '" + tgt + "' for card " + cardId + " (ignored)");
                        }
                    }

                    temp.get(cardId).add(e);
                }
            }
        }

        for (Map.Entry<String, List<Effect>> entry : temp.entrySet()) {
            BossCard bc = byId.get(entry.getKey());
            bc.setCardEffect(entry.getValue().toArray(new Effect[0]));
        }
    }


    /**
     * Loads choice groups and options for the given cards and attaches them.
     * Effects referenced by options are resolved via {@link #loadEffectsByIds(Connection, List)}.
     *
     * @param connection open JDBC connection (not closed here)
     * @param playerCards cards to enrich; must be non-null
     * @throws SQLException if any query fails
     */
    public void loadAndAttachChoiceGroupsPlayer(Connection connection, List<PlayerCard> playerCards) throws SQLException {
        if (playerCards.isEmpty()) return;

        Map<String, PlayerCard> byId = new HashMap<>();
        for (PlayerCard pc : playerCards) {
            byId.put(pc.getCardId(), pc);
        }

        String sqlGroups = """
        SELECT choice_group_id, card_id, pick_mode
        FROM effect_choice_group
        WHERE card_id IN (%s)
        ORDER BY card_id, choice_group_id
    """.formatted(placeholders(playerCards.size()));

        Map<String, EffectChoiceGroup> groupsById = new LinkedHashMap<>();

        try (PreparedStatement ps = connection.prepareStatement(sqlGroups)) {
            int i = 1;
            for (String id : byId.keySet()) ps.setString(i++, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String groupId = rs.getString("choice_group_id");
                    String cardId = rs.getString("card_id");
                    String pickMode = rs.getString("pick_mode");

                    EffectChoiceGroup group = new EffectChoiceGroup(groupId, pickMode);
                    groupsById.put(groupId, group);

                    PlayerCard card = byId.get(cardId);
                    if (card != null) {
                        card.addChoiceGroup(group);
                    }
                }
            }
        }

        if (groupsById.isEmpty()) return;

        String sqlOptions = """
        SELECT choice_option_id, choice_group_id, probability, effect_id
        FROM effect_choice_option_map
        WHERE choice_group_id IN (%s)
        ORDER BY choice_group_id, choice_option_id
    """.formatted(placeholders(groupsById.size()));

        List<ChoiceRow> rows = new ArrayList<>();
        Set<String> effectIds = new LinkedHashSet<>();

        try (PreparedStatement ps = connection.prepareStatement(sqlOptions)) {
            int i = 1;
            for (String gid : groupsById.keySet()) ps.setString(i++, gid);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String optId = rs.getString("choice_option_id");
                    String groupId = rs.getString("choice_group_id");
                    double probability = rs.getDouble("probability");
                    String effectId = rs.getString("effect_id");

                    rows.add(new ChoiceRow(optId, groupId, probability, effectId));
                    if (effectId != null) effectIds.add(effectId);
                }
            }
        }

        Map<String, Effect> effectsById = loadEffectsByIds(connection, new ArrayList<>(effectIds));

        for (ChoiceRow r : rows) {
            EffectChoiceGroup group = groupsById.get(r.groupId);
            if (group == null) continue;

            Effect effect = null;
            if (r.effectId != null) {
                effect = effectsById.get(r.effectId);
            }

            EffectChoiceOption opt = new EffectChoiceOption(r.optionId, r.probability, effect);
            group.addOption(opt);
        }

    }

    /** Internal row holder for choice options. */
    private static class ChoiceRow {
        final String optionId;
        final String groupId;
        final double probability;
        final String effectId;

        ChoiceRow(String optionId, String groupId, double probability, String effectId) {
            this.optionId = optionId;
            this.groupId = groupId;
            this.probability = probability;
            this.effectId = effectId;
        }
    }

    /**
     * Maps DB operator strings to {@link OperatorType}.
     *
     * @throws IllegalArgumentException if the operator string is unknown
     */
    private static OperatorType mapOperator(String dbOperator) {
        if (dbOperator == null) return null;
        String s = dbOperator.trim();

        if ("ADDITION".equalsIgnoreCase(s)) return OperatorType.ADDITION;
        if ("SUBTRACTION".equalsIgnoreCase(s)) return OperatorType.SUBTRACTION;
        if ("MULTIPLICATION".equalsIgnoreCase(s)) return OperatorType.MULTIPLICATION;
        if ("DIVISION".equalsIgnoreCase(s)) return OperatorType.DIVISION;

        // Jetzt ignorieren bis andere Effeke implementiert wird
        if ("SET".equalsIgnoreCase(s)) return null;

        if ("Addition".equalsIgnoreCase(s)) return OperatorType.ADDITION;
        if ("Subtraktion".equalsIgnoreCase(s)) return OperatorType.SUBTRACTION;
        if ("Multiplikation".equalsIgnoreCase(s)) return OperatorType.MULTIPLICATION;
        if ("Division".equalsIgnoreCase(s)) return OperatorType.DIVISION;

        throw new IllegalArgumentException("Unknown operator: " + dbOperator);
    }
}