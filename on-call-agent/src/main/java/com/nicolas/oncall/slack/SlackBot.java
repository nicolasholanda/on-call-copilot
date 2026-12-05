package com.nicolas.oncall.slack;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.nicolas.oncall.incident.IncidentService;
import com.slack.api.bolt.App;
import com.slack.api.bolt.AppConfig;
import com.slack.api.bolt.request.builtin.BlockActionRequest;
import com.slack.api.bolt.socket_mode.SocketModeApp;
import com.slack.api.model.event.MessageBotEvent;
import com.slack.api.model.event.MessageChangedEvent;
import com.slack.api.model.event.MessageEvent;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class SlackBot {

    private final SocketModeApp socketModeApp;

    public SlackBot(@Value("${slack.bot-token}") String botToken, @Value("${slack.app-token}") String appToken,
                    @Value("${slack.channel-id}") String channelId, IncidentService incidents) throws Exception {
        App app = new App(AppConfig.builder().singleTeamBotToken(botToken).build());

        app.blockAction(SlackActions.APPROVE_ACTION, (req, ctx) -> {
            incidents.approveAction(value(req), userId(req));
            return ctx.ack();
        });
        app.blockAction(SlackActions.REJECT_ACTION, (req, ctx) -> {
            incidents.rejectAction(value(req), userId(req));
            return ctx.ack();
        });
        app.blockAction(SlackActions.APPROVE_RUNBOOK, (req, ctx) -> {
            incidents.approveRunbook(value(req), userId(req));
            return ctx.ack();
        });
        app.blockAction(SlackActions.REJECT_RUNBOOK, (req, ctx) -> {
            incidents.rejectRunbook(value(req), userId(req));
            return ctx.ack();
        });

        app.event(MessageEvent.class, (payload, ctx) -> {
            MessageEvent event = payload.getEvent();
            boolean threadReply = event.getThreadTs() != null && !event.getThreadTs().equals(event.getTs());
            if (threadReply && event.getBotId() == null && channelId.equals(event.getChannel())) {
                incidents.handleThreadMessage(event.getThreadTs(), event.getUser(), event.getText());
            }
            return ctx.ack();
        });
        app.event(MessageBotEvent.class, (payload, ctx) -> ctx.ack());
        app.event(MessageChangedEvent.class, (payload, ctx) -> ctx.ack());

        app.command("/force-alert", (req, ctx) -> {
            incidents.open("payment-service error spike", "Alert forced manually from Slack", "forced-" + UUID.randomUUID());
            return ctx.ack("Forcing an alert...");
        });

        this.socketModeApp = new SocketModeApp(appToken, app);
    }

    @PostConstruct
    public void start() throws Exception {
        socketModeApp.startAsync();
    }

    @PreDestroy
    public void stop() throws Exception {
        socketModeApp.stop();
    }

    private static String value(BlockActionRequest req) {
        return req.getPayload().getActions().get(0).getValue();
    }

    private static String userId(BlockActionRequest req) {
        return req.getPayload().getUser().getId();
    }
}
