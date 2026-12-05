package com.nicolas.oncall.slack;

import static com.slack.api.model.block.Blocks.actions;
import static com.slack.api.model.block.Blocks.asBlocks;
import static com.slack.api.model.block.Blocks.markdown;
import static com.slack.api.model.block.composition.BlockCompositions.plainText;
import static com.slack.api.model.block.element.BlockElements.asElements;
import static com.slack.api.model.block.element.BlockElements.button;

import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.slack.api.Slack;
import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.response.chat.ChatPostMessageResponse;
import com.slack.api.model.block.LayoutBlock;

@Component
public class SlackNotifier {

    private static final Logger log = LoggerFactory.getLogger(SlackNotifier.class);

    private final MethodsClient client;
    private final String channelId;

    public SlackNotifier(@Value("${slack.bot-token}") String botToken, @Value("${slack.channel-id}") String channelId) {
        this.client = Slack.getInstance().methods(botToken);
        this.channelId = channelId;
    }

    public String post(String threadTs, String markdownText) {
        return post(threadTs, asBlocks(markdown(m -> m.text(markdownText))), markdownText);
    }

    public String postApproval(String threadTs, String markdownText, String approveActionId, String rejectActionId, String value) {
        List<LayoutBlock> blocks = asBlocks(
                markdown(m -> m.text(markdownText)),
                actions(a -> a.elements(asElements(
                        button(b -> b.actionId(approveActionId).text(plainText("Approve")).style("primary").value(value)),
                        button(b -> b.actionId(rejectActionId).text(plainText("Reject")).style("danger").value(value))))));
        return post(threadTs, blocks, markdownText);
    }

    public void replace(String ts, String markdownText) {
        try {
            client.chatUpdate(r -> r.channel(channelId).ts(ts).text(markdownText).blocks(asBlocks(markdown(m -> m.text(markdownText)))));
        } catch (IOException | SlackApiException e) {
            log.error("Failed to update Slack message {}", ts, e);
        }
    }

    private String post(String threadTs, List<LayoutBlock> blocks, String fallbackText) {
        try {
            ChatPostMessageResponse response = client.chatPostMessage(r -> r.channel(channelId).threadTs(threadTs).text(fallbackText).blocks(blocks));
            if (!response.isOk()) {
                log.error("Slack rejected message: {}", response.getError());
                return null;
            }
            return response.getTs();
        } catch (IOException | SlackApiException e) {
            log.error("Failed to post Slack message", e);
            return null;
        }
    }
}
