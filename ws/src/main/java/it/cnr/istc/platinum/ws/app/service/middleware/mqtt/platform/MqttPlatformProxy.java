package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import java.io.FileInputStream;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import it.cnr.istc.platinum.ws.app.service.ex.CommandMqttPublisherException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.pst.platinum.ai.executive.pdb.ExecutionNode;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;
import it.cnr.istc.pst.platinum.control.lang.ex.PlatformException;
import it.cnr.istc.pst.platinum.control.platform.PlatformProxy;

/**
 * 
 */
@Service
public class MqttPlatformProxy extends PlatformProxy {

    private static final Logger logger = LoggerFactory.getLogger(MqttPlatformProxy.class);

    @Autowired
	private MqttBrokerService broker;                                   // the broker encapsulating the middleware

    private Map<String, String> command2dispatchTopic;	                // map platform commands to Mqtt dispatch topics
    private Map<String, MqttCommandPublisher> topic2publisher;	        // map Mqtt topic to publisher
    private Set<String> subscribedTopics;                               // subscribed topics
    private Map<String, Set<String>> component2excluded;                // excluded commands by component

    private List<MqttGoalListener> gListeners;
    private List<MqttFeedbackListener> fListeners;

    /**
     * 
     */
    public MqttPlatformProxy() {

        // initialize data structures
        this.command2dispatchTopic = new HashMap<>();
        this.topic2publisher = new HashMap<>();
        this.subscribedTopics = new HashSet<>();
        this.component2excluded = new HashMap<>();

        gListeners = new ArrayList<>();
        fListeners = new ArrayList<>();
    }

    /**
     * 
     */
    @Override
    public void initialize(String cfgFile) throws PlatformException {
        
        // set observation counter
        obsIdCounter.set(0);
        cmdIdCounter.set(0);

        // clear data structures
        this.command2dispatchTopic.clear();
        this.topic2publisher.clear();
        this.dispatchedIndex.clear();
        this.subscribedTopics.clear();

        try {

            // parse platform configuration from file
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();

            // parse XML document
            Document document = builder.parse(new FileInputStream(cfgFile));
            // prepare XPath expression
            XPathFactory xpf = XPathFactory.newInstance();
            XPath xp = xpf.newXPath();

            // get (input) goal topic(s)
            XPathExpression expression = xp.compile("//goal-topic");
            NodeList elements = (NodeList) expression.evaluate(document, XPathConstants.NODESET);
            for (int i = 0; i < elements.getLength(); i++) {

                // get node element
                Node topic = elements.item(i);
                // get topic name
                Attr topicName = (Attr) topic.getAttributes().getNamedItem("name");
                // get delegate class
                Attr delegateClass = (Attr) topic.getAttributes().getNamedItem("delegate");

                // subscribe to topic if necessary
                if (!this.subscribedTopics.contains(topicName.getValue().trim().toLowerCase())) {

                    // index topic
                    this.subscribedTopics.add(topicName.getValue().trim().toLowerCase());
                    logger.info("... subscribing to topic " + topicName.getValue().trim().toLowerCase() + " ...");

                    // create observation listener
                    Class<? extends MqttGoalListener> clazz = (Class<? extends MqttGoalListener>)
                            Class.forName(delegateClass.getValue().trim());
                    Constructor<? extends MqttGoalListener> c =
                            clazz.getDeclaredConstructor(
                                MqttPlatformProxy.class, 
                                MqttBrokerService.class, 
                                String.class);

                    // set visibility of constructor
                    c.setAccessible(true);
                    // create instance
                    MqttGoalListener listener = c.newInstance(
                        this, 
                        this.broker,
                        topicName.getValue().trim());

                    // start listener
                    listener.start();
                    // add goal listener to the list
                    gListeners.add(listener);
                }
            }

            // get platform commands
            expression = xp.compile("//command");
            elements = (NodeList) expression.evaluate(document, XPathConstants.NODESET);
            for (int i = 0; i < elements.getLength(); i++) {

                // get command element
                Node cmd = elements.item(i);

                // index command name
                Attr cmdName = (Attr) cmd.getAttributes().getNamedItem("name");
                Attr compName = (Attr) cmd.getAttributes().getNamedItem("component");
                Attr exclude = (Attr) cmd.getAttributes().getNamedItem("exclude");
                logger.info("... parsing cmd: " + compName.getValue() + "." + cmdName.getValue() + " <<");

                // check if attribute "exclude" has been set
                if (exclude != null) {

                    // set exclude
                    if (!this.component2excluded.containsKey(compName.getValue().trim().toLowerCase())) {
                        this.component2excluded.put(compName.getValue().trim().toLowerCase(), new HashSet<String>());
                    }

                    // check excluded values - expected a list separated by space
                    String[] values = exclude.getValue().split(" ");
                    // add values
                    for (String val : values) {
                        // add the value to exclude
                        this.component2excluded.get(compName.getValue().trim().toLowerCase())
                                .add(val.trim().toLowerCase());
                    }
                }

                // get command dispatch topic info
                expression = xp.compile("//command[@name= '" + cmdName.getValue() +  "' and @component= '" + compName.getValue() + "']/dispatch-topic");
                NodeList list = (NodeList) expression.evaluate(document, XPathConstants.NODESET);
                // get dispatch topic
                Node dispatchTopic = list.item(0);
                // get dispatch topic name
                Attr dispatchTopicName = (Attr) dispatchTopic.getAttributes().getNamedItem("name");
                // get publisher class
                Attr publisherClass = (Attr) dispatchTopic.getAttributes().getNamedItem("publisher");

                // index dispatching topic by platform command
                this.command2dispatchTopic.put(
                        compName.getValue().trim().toLowerCase() + "." + cmdName.getValue().trim().toLowerCase(),
                        dispatchTopicName.getValue().trim().toLowerCase());

                // create publisher if necessary
                if (!this.topic2publisher.containsKey(dispatchTopicName.getValue().trim().toLowerCase())) {
                    
                    // create publisher instance
                    Class<? extends MqttCommandPublisher> clazz = (Class<? extends MqttCommandPublisher>)
                            Class.forName(publisherClass.getValue().trim());
                    Constructor<? extends MqttCommandPublisher> c =
                            clazz.getDeclaredConstructor(
                                MqttBrokerService.class, 
                                String.class);
                    
                            // set constructor visibility
                    c.setAccessible(true);
                    // create instance
                    MqttCommandPublisher publisher = c.newInstance(
                        this.broker,
                        dispatchTopicName.getValue().trim());

                    // index publisher by topic
                    this.topic2publisher.put(dispatchTopicName.getValue().trim().toLowerCase(), publisher);
                    logger.info("... creating publisher to topic " + dispatchTopicName.getValue().trim().toLowerCase() + " ...");
                }

                // get command feedback topic info
                expression = xp.compile("//command[@name= '" + cmdName.getValue() +  "' and @component= '" + compName.getValue() + "']/feedback-topic");
                list = (NodeList) expression.evaluate(document, XPathConstants.NODESET);
                // check feedback tag
                if (list != null && list.item(0) != null) {

                    // get feedback topic
                    Node feedbackTopic = list.item(0);
                    // get feedback topic name
                    Attr feedbackTopicName = (Attr) feedbackTopic.getAttributes().getNamedItem("name");
                    // get delegate class
                    Attr delegateClass = (Attr) feedbackTopic.getAttributes().getNamedItem("delegate");

                    // subscribe to topic if necessary
                    if (!this.subscribedTopics.contains(feedbackTopicName.getValue().trim().toLowerCase())) {
                        // index topic
                        this.subscribedTopics.add(feedbackTopicName.getValue().trim().toLowerCase());
                        logger.info("... subscribing to topic " + feedbackTopicName.getValue().trim().toLowerCase() + " ...");

                        // create feedback listener
                        Class<? extends MqttFeedbackListener> clazz = (Class<? extends MqttFeedbackListener>)
                                Class.forName(delegateClass.getValue().trim());
                        Constructor<? extends MqttFeedbackListener> c =
                                clazz.getDeclaredConstructor(MqttPlatformProxy.class, 
                                MqttBrokerService.class, 
                                String.class);

                        // set constructor visible
                        c.setAccessible(true);
                        // create instance
                        MqttFeedbackListener listener = c.newInstance(
                            this,
                            this.broker,
                            feedbackTopicName.getValue().trim());

                        // start listener
                        listener.start();
                        // add listeners to the list
                        this.fListeners.add(listener);
                    }
                }
            }

        } catch (Exception ex) {
            throw new PlatformException(ex.getMessage());
        }
    }

    /**
     * The default behavior is to dispatch any node associated with the tokens
     * of primitive state variables.
     *
     * Check the platform configuration file with the dispatching and feedback specifications
     * 
     */
    @Override
    public boolean isPlatformCommand(ExecutionNode node) {

        // set dispatch flag
        boolean toDispatch = false;
        // check token name
        String cmdName = extractCommandName(node);
        // check component name
        String compName = node.getComponent();

        // check if excluded
        boolean excluded = this.component2excluded.containsKey(compName.trim().toLowerCase()) &&
                this.component2excluded.get(compName.trim().toLowerCase()).contains(cmdName.trim().toLowerCase());

        // check excluded flag
        if (!excluded) {

            // check if there is a specific dispatching topic for this node
            toDispatch = this.command2dispatchTopic.containsKey(compName.trim().toLowerCase() + "." + cmdName.trim().toLowerCase());

            // check if there is a default dispatching command for the component
            if (!toDispatch) {
                // check component default dispatching command
                toDispatch = this.command2dispatchTopic.containsKey(compName.trim().toLowerCase() + ".*");
            }

            // check if there is a default dispatching command
            if (!toDispatch) {
                // check default
                toDispatch = this.command2dispatchTopic.containsKey("*.*");
            }
        }

        // get flag
        return toDispatch;
    }

    /**
     * 
     */
    @Override
    public PlatformCommand executeNode(ExecutionNode node) throws PlatformException {

        // get command id
        int id = cmdIdCounter.getAndIncrement();
        // extract command information
        String cmdName = extractCommandName(node);
        String compName = node.getComponent();
        // extract command parameters
        String[] cmdParams = extractCommandParameters(node);

        //  create platform command
        PlatformCommand cmd = new PlatformCommand(
                id,
                cmdName,
                cmdParams,
                node,
                1);

        // get dispatcher topic
        String topic = this.command2dispatchTopic.get(
                compName.trim().toLowerCase() + "." + cmdName.trim().toLowerCase());

        // check default dispatching topic of the component
        if (topic == null) {
            // get default dispatching topic of the component (if any)
            topic = this.command2dispatchTopic.get(
                    compName.trim().toLowerCase() + ".*");
        }

        // check default dispatching topic
        if (topic == null) {
            // get default dispatching topic
            topic = this.command2dispatchTopic.get("*.*");
        }

        try {

            // get message publisher
            MqttCommandPublisher publisher = this.topic2publisher.get(topic);
            // publish message
            publisher.publish(cmd);
            // add command to dispatched index
            this.dispatchedIndex.put(cmd.getId(), cmd);

        } catch (CommandMqttPublisherException ex) {
            // throw platform exception
            throw new PlatformException(ex.getMessage());
        }

        // get dispatched command
        return cmd;
    }

    /**
     * 
     */
    @Override
    public PlatformCommand startNode(ExecutionNode node) throws PlatformException {

        // get command id
        int id = cmdIdCounter.getAndIncrement();
        // extract command information
        String cmdName = extractCommandName(node);
        String compName = node.getComponent();
        // extract command parameters
        String[] cmdParams = extractCommandParameters(node);

        //  create platform command
        PlatformCommand cmd = new PlatformCommand(
                id,
                cmdName,
                cmdParams,
                node,
                1);

        // get dispatcher topic
        String topic = this.command2dispatchTopic.get(
                compName.trim().toLowerCase() + "." + cmdName.trim().toLowerCase());

        // check default dispatching topic of the component
        if (topic == null) {
            // get default dispatching topic of the component (if any)
            topic = this.command2dispatchTopic.get(
                    compName.trim().toLowerCase() + ".*");
        }

        // check default dispatching topic
        if (topic == null) {
            // get default dispatching topic
            topic = this.command2dispatchTopic.get("*.*");
        }


        try {

            // get message publisher
            MqttCommandPublisher publisher = this.topic2publisher.get(topic);
            // publish message
            publisher.publish(cmd);
            // add command to dispatched index
            this.dispatchedIndex.put(cmd.getId(), cmd);

        } catch (CommandMqttPublisherException ex) {
            throw new PlatformException(ex.getMessage());
        }

        // get dispatched command
        return cmd;
    }

    /**
     * 
     */
    @Override
    public void stopNode(ExecutionNode node) throws PlatformException {

        // get command id
        int id = cmdIdCounter.getAndIncrement();
        // extract command information
        String cmdName = extractCommandName(node);
        String compName = node.getComponent();
        // extract command parameters
        String[] cmdParams = extractCommandParameters(node);

        //  create platform command
        PlatformCommand cmd = new PlatformCommand(
                id,
                cmdName,
                cmdParams,
                node,
                0);

        // get dispatcher topic
        String topic = this.command2dispatchTopic.get(
                compName.trim().toLowerCase() + "." + cmdName.trim().toLowerCase());

        // check default dispatching topic of the component
        if (topic == null) {
            // get default dispatching topic of the component (if any)
            topic = this.command2dispatchTopic.get(
                    compName.trim().toLowerCase() + ".*");
        }

        // check default dispatching topic
        if (topic == null) {
            // get default dispatching topic
            topic = this.command2dispatchTopic.get("*.*");
        }

        try {

            // get message publisher
            MqttCommandPublisher publisher = this.topic2publisher.get(topic);
            // publish message
            publisher.publish(cmd);
            // add command to dispatched index
            this.dispatchedIndex.put(cmd.getId(), cmd);

        } catch (CommandMqttPublisherException ex) {
            throw new PlatformException(ex.getMessage());
        }
    }
}
