package com.thirdwick.chattweaks.chat;

import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import com.thirdwick.chattweaks.mixin.GuiNewChatAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class ChatManager {
    private static final ChatManager INSTANCE = new ChatManager();
    private static final Logger LOGGER = LogManager.getLogger("Chat Tweaks");
    private static final Pattern FORMATTING = Pattern.compile("\u00a7[0-9A-FK-ORa-fk-or]");
    private static final Pattern SENDER = Pattern
            .compile("^(?:(?:[A-Za-z]+\\s+)?\\[[^\\]]+\\]\\s*)*([A-Za-z0-9_]{1,16}):");
    private static final Pattern DM_CONTACT = Pattern.compile("([A-Za-z0-9_]{1,16})$");

    private final List<ChatMessage> history = new ArrayList<ChatMessage>();
    private final List<SeenMessage> recentIncoming = new ArrayList<SeenMessage>();
    private final Map<ChatLine, ChatMessage> lineMessages = new IdentityHashMap<ChatLine, ChatMessage>();
    private final Map<Integer, ChatMessage> idMessages = new java.util.HashMap<Integer, ChatMessage>();
    private final Map<ChatMessage.Tab, Integer> unread = new java.util.EnumMap<ChatMessage.Tab, Integer>(
            ChatMessage.Tab.class);
    private final Map<ChatMessage.Tab, Long> tabRevisions = new java.util.EnumMap<ChatMessage.Tab, Long>(
            ChatMessage.Tab.class);
    private long nextMessageId = 1L;
    private long historyRevision;
    private long cachedContactRevision = -1L;
    private List<String> cachedDmContacts = Collections.emptyList();
    private long lastDebugMessageId = Long.MIN_VALUE;
    private ChatMessage pendingMessage;
    private String cachedFilterSource;
    private List<Pattern> cachedFilters = Collections.emptyList();
    private String lastInvalidFilterSource;
    private String lastInvalidSearchSource;
    private ChatMessage.Tab activeTab = ChatMessage.Tab.ALL;
    private ChatMessage.Tab inputTab = ChatMessage.Tab.ALL;
    private String selectedDmContact;
    private String searchText = "";
    private boolean searchRegex;
    private Pattern searchPattern;

    private ChatManager() {
        for (ChatMessage.Tab tab : ChatMessage.Tab.values()) {
            unread.put(tab, 0);
            tabRevisions.put(tab, 0L);
        }
    }

    public static ChatManager getInstance() {
        return INSTANCE;
    }

    public synchronized boolean interceptIncoming(IChatComponent component) {
        if (component == null)
            return false;
        String plain = stripFormatting(component.getUnformattedText());
        if (matchesBlockedFilter(plain) || isBlockedPlayer(plain))
            return true;

        ChatMessage.Tab tab = classify(plain);
        long now = System.currentTimeMillis();
        ChatMessage duplicate = findDuplicate(plain, now);
        if (duplicate != null) {
            duplicate.incrementRepetitions(now);
            touchHistory(duplicate.getTab());
            recordIncoming(plain, now, duplicate);
            redrawDuplicate(duplicate);
            incrementUnread(tab);
            return true;
        }

        ChatMessage message = new ChatMessage(nextMessageId++, now, component, plain, findSender(plain), tab, false);
        history.add(message);
        touchHistory(tab);
        idMessages.put(vanillaId(message), message);
        recordIncoming(plain, now, message);
        pendingMessage = message;
        trimHistory();
        incrementUnread(tab);
        return false;
    }

    public synchronized void finishIncoming() {
        pendingMessage = null;
    }

    public synchronized ChatMessage getPendingMessage() {
        return pendingMessage;
    }

    public synchronized void bindNewLines(List<ChatLine> before, List<ChatLine> after, ChatMessage target) {
        if (target == null)
            return;
        for (ChatLine line : after) {
            if (!before.contains(line))
                lineMessages.put(line, target);
        }
    }

    public synchronized void addLocal(String text) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI == null)
            return;
        IChatComponent component = new ChatComponentText(text);
        ChatMessage message = new ChatMessage(nextMessageId++, System.currentTimeMillis(), component,
                stripFormatting(component.getUnformattedText()), null, ChatMessage.Tab.ALL, true);
        history.add(message);
        touchHistory(ChatMessage.Tab.ALL);
        idMessages.put(vanillaId(message), message);
        trimHistory();
        pendingMessage = message;
        GuiNewChat chat = mc.ingameGUI.getChatGUI();
        int vanillaId = vanillaId(message);
        chat.printChatMessageWithOptionalDeletion(component, vanillaId);
        pendingMessage = null;
    }

    private synchronized void redrawDuplicate(ChatMessage message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI == null)
            return;
        GuiNewChat chat = mc.ingameGUI.getChatGUI();
        GuiNewChatAccessor accessor = (GuiNewChatAccessor) chat;
        int previousScroll = accessor.chattweaks$getScrollPos();
        Iterator<Map.Entry<ChatLine, ChatMessage>> oldLines = lineMessages.entrySet().iterator();
        while (oldLines.hasNext()) {
            if (oldLines.next().getValue() == message)
                oldLines.remove();
        }
        pendingMessage = message;
        chat.printChatMessageWithOptionalDeletion(message.getDisplayComponent(), vanillaId(message));
        accessor.chattweaks$setScrollPos(previousScroll);
        pendingMessage = null;
    }

    private int vanillaId(ChatMessage message) {
        return (int) (0x40000000L + message.getId());
    }

    private ChatMessage findDuplicate(String plain, long now) {
        if (recentIncoming.isEmpty())
            return null;
        int mode = ChatTweaksConfig.duplicateMode;
        if (mode == 0) {
            SeenMessage last = recentIncoming.get(recentIncoming.size() - 1);
            return last.plainText.equals(plain) ? last.message : null;
        }
        if (mode == 1) {
            long window = Math.max(1, ChatTweaksConfig.duplicateTimeSeconds) * 1000L;
            for (int i = recentIncoming.size() - 1; i >= 0; i--) {
                SeenMessage candidate = recentIncoming.get(i);
                if (now - candidate.receivedAt > window)
                    break;
                if (candidate.plainText.equals(plain))
                    return candidate.message;
            }
            return null;
        }
        int limit = Math.max(1, ChatTweaksConfig.duplicateHistorySize);
        int checked = 0;
        for (int i = recentIncoming.size() - 1; i >= 0 && checked < limit; i--) {
            SeenMessage candidate = recentIncoming.get(i);
            if (candidate.plainText.equals(plain))
                return candidate.message;
            checked++;
        }
        return null;
    }

    private void recordIncoming(String plain, long receivedAt, ChatMessage message) {
        recentIncoming.add(new SeenMessage(plain, receivedAt, message));
        if (recentIncoming.size() > 32000)
            recentIncoming.remove(0);
    }

    private boolean matchesBlockedFilter(String plain) {
        for (Pattern pattern : getFilters()) {
            if (pattern.matcher(plain).find())
                return true;
        }
        return false;
    }

    private List<Pattern> getFilters() {
        String source = ChatTweaksConfig.messageFilters == null ? "" : ChatTweaksConfig.messageFilters;
        if (source.equals(cachedFilterSource))
            return cachedFilters;
        cachedFilterSource = source;
        List<Pattern> compiled = new ArrayList<Pattern>();
        for (String line : source.split("\\r?\\n")) {
            if (line.trim().isEmpty())
                continue;
            try {
                compiled.add(Pattern.compile(line));
            } catch (PatternSyntaxException exception) {
                if (!source.equals(lastInvalidFilterSource)) {
                    LOGGER.warn("Invalid Chat Tweaks message filter regex '{}': {}", line, exception.getDescription());
                }
                lastInvalidFilterSource = source;
            }
        }
        cachedFilters = compiled;
        return cachedFilters;
    }

    private boolean isBlockedPlayer(String plain) {
        String sender = findSender(plain);
        if (sender == null || ChatTweaksConfig.blockedPlayers == null)
            return false;
        for (String line : ChatTweaksConfig.blockedPlayers.split("\\r?\\n")) {
            if (sender.equalsIgnoreCase(line.trim()))
                return true;
        }
        return false;
    }

    private void incrementUnread(ChatMessage.Tab tab) {
        if (activeTab != ChatMessage.Tab.ALL)
            unread.put(ChatMessage.Tab.ALL, unread.get(ChatMessage.Tab.ALL) + 1);
        if (tab != ChatMessage.Tab.ALL && tab != activeTab)
            unread.put(tab, unread.get(tab) + 1);
    }

    private void trimHistory() {
        int limit = Math.max(100, Math.min(32000, ChatTweaksConfig.historyLimit));
        while (history.size() > limit) {
            ChatMessage removed = history.remove(0);
            touchHistory(removed.getTab());
            idMessages.remove(vanillaId(removed));
            Iterator<SeenMessage> seenIterator = recentIncoming.iterator();
            while (seenIterator.hasNext()) {
                if (seenIterator.next().message == removed)
                    seenIterator.remove();
            }
            Iterator<Map.Entry<ChatLine, ChatMessage>> iterator = lineMessages.entrySet().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getValue() == removed)
                    iterator.remove();
            }
        }
    }

    public synchronized boolean isVisible(ChatLine line) {
        ChatMessage message = lineMessages.get(line);
        if (message == null)
            return true;
        if (message.isHidden())
            return false;
        if (activeTab != ChatMessage.Tab.ALL)
            return message.getTab() == activeTab;
        if (searchText.isEmpty())
            return true;
        String candidate = message.getPlainText();
        if (searchRegex) {
            try {
                if (searchPattern == null || !searchText.equals(searchPattern.pattern())) {
                    searchPattern = Pattern.compile(searchText, Pattern.CASE_INSENSITIVE);
                }
                return searchPattern.matcher(candidate).find();
            } catch (PatternSyntaxException exception) {
                if (!searchText.equals(lastInvalidSearchSource)) {
                    LOGGER.warn("Invalid Chat Tweaks search regex '{}': {}", searchText, exception.getDescription());
                    lastInvalidSearchSource = searchText;
                }
                return false;
            }
        }
        return candidate.toLowerCase(java.util.Locale.ROOT).contains(searchText.toLowerCase(java.util.Locale.ROOT));
    }

    public synchronized ChatMessage messageFor(ChatLine line) {
        return lineMessages.get(line);
    }

    public synchronized ChatMessage messageForVanillaId(int vanillaId) {
        return idMessages.get(vanillaId);
    }

    public synchronized void removeLinesForVanillaId(int vanillaId) {
        Iterator<Map.Entry<ChatLine, ChatMessage>> iterator = lineMessages.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getKey().getChatLineID() == vanillaId)
                iterator.remove();
        }
    }

    public synchronized void clear() {
        history.clear();
        recentIncoming.clear();
        lineMessages.clear();
        idMessages.clear();
        pendingMessage = null;
        selectedDmContact = null;
        for (ChatMessage.Tab tab : ChatMessage.Tab.values())
            touchHistory(tab);
        for (ChatMessage.Tab tab : ChatMessage.Tab.values())
            unread.put(tab, 0);
    }

    public synchronized void selectTab(ChatMessage.Tab tab) {
        activeTab = tab;
        inputTab = tab;
        unread.put(tab, 0);
    }

    public synchronized void selectDisplayTab(ChatMessage.Tab tab) {
        activeTab = tab;
        unread.put(tab, 0);
    }

    public synchronized void setInputTab(ChatMessage.Tab tab) {
        inputTab = tab;
        unread.put(tab, 0);
    }

    public synchronized ChatMessage.Tab getActiveTab() {
        return activeTab;
    }

    public synchronized ChatMessage.Tab getInputTab() {
        return inputTab;
    }

    public synchronized int getUnread(ChatMessage.Tab tab) {
        return unread.get(tab);
    }

    public synchronized List<String> getDmContacts() {
        if (cachedContactRevision == historyRevision)
            return new ArrayList<String>(cachedDmContacts);
        List<String> contacts = new ArrayList<String>();
        Set<String> normalizedContacts = new LinkedHashSet<String>();
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessage message = history.get(i);
            if (message.getTab() != ChatMessage.Tab.DM)
                continue;
            String contact = findDmContact(message.getPlainText());
            if (contact != null && normalizedContacts.add(contact.toLowerCase(Locale.ROOT))) {
                contacts.add(contact);
            }
        }
        cachedDmContacts = contacts;
        cachedContactRevision = historyRevision;
        return new ArrayList<String>(cachedDmContacts);
    }

    public synchronized void selectDmContact(String contact) {
        selectedDmContact = null;
        if (contact == null)
            return;
        for (String available : getDmContacts()) {
            if (available.equalsIgnoreCase(contact)) {
                selectedDmContact = available;
                return;
            }
        }
    }

    public synchronized String getSelectedDmContact() {
        return selectedDmContact;
    }

    public synchronized void setSearch(String text, boolean regex) {
        searchText = text == null ? "" : text;
        searchRegex = regex;
        searchPattern = null;
    }

    public synchronized List<ChatMessage> snapshot() {
        return new ArrayList<ChatMessage>(history);
    }

    public synchronized long getHistoryRevision() {
        return historyRevision;
    }

    public synchronized long getHistoryRevision(ChatMessage.Tab tab) {
        return tabRevisions.get(tab);
    }

    public synchronized void hide(ChatMessage message) {
        if (message != null && !message.isHidden()) {
            message.setHidden(true);
            touchHistory(message.getTab());
        }
    }

    private void touchHistory(ChatMessage.Tab tab) {
        historyRevision++;
        tabRevisions.put(tab, tabRevisions.get(tab) + 1L);
    }

    public static String stripFormatting(String text) {
        return FORMATTING.matcher(text == null ? "" : text).replaceAll("");
    }

    public static ChatMessage.Tab classify(String plain) {
        if (plain.startsWith("Party >"))
            return ChatMessage.Tab.PARTY;
        if (plain.startsWith("Guild >") || plain.startsWith("Officer >"))
            return ChatMessage.Tab.GUILD;
        if (plain.startsWith("From ") || plain.startsWith("To "))
            return ChatMessage.Tab.DM;
        return ChatMessage.Tab.ALL;
    }

    public static String findSender(String plain) {
        if (plain == null)
            return null;
        Matcher matcher = SENDER.matcher(plain.trim());
        return matcher.find() ? matcher.group(1) : null;
    }

    public static String findDmContact(String plain) {
        String text = stripFormatting(plain);
        if (!text.startsWith("From ") && !text.startsWith("To "))
            return null;
        int colon = text.indexOf(':');
        if (colon < 0)
            return null;
        String header = text.substring(0, colon).trim();
        Matcher matcher = DM_CONTACT.matcher(header);
        return matcher.find() ? matcher.group(1) : null;
    }

    public static String findFirstTabPlayerName(String message, Set<String> lowerCasePlayerNames) {
        if (message == null || lowerCasePlayerNames == null || lowerCasePlayerNames.isEmpty())
            return null;
        String plain = stripFormatting(message);
        int headerEnd = plain.indexOf(':');
        if (headerEnd < 0)
            return null;

        for (int index = 0; index < headerEnd;) {
            while (index < headerEnd && !isPlayerNameCharacter(plain.charAt(index)))
                index++;
            int start = index;
            while (index < headerEnd && isPlayerNameCharacter(plain.charAt(index)))
                index++;
            if (start < index && index - start <= 16) {
                String candidate = plain.substring(start, index);
                if (lowerCasePlayerNames.contains(candidate.toLowerCase(Locale.ROOT)))
                    return candidate;
            }
        }
        return null;
    }

    private static boolean isPlayerNameCharacter(char character) {
        return character >= 'A' && character <= 'Z' || character >= 'a' && character <= 'z'
                || character >= '0' && character <= '9' || character == '_';
    }

    private static final class SeenMessage {
        private final String plainText;
        private final long receivedAt;
        private final ChatMessage message;

        private SeenMessage(String plainText, long receivedAt, ChatMessage message) {
            this.plainText = plainText;
            this.receivedAt = receivedAt;
            this.message = message;
        }
    }
}
