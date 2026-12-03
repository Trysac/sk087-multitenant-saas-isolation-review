// inert sample, never executed
package sample;

class Publisher {
  String tenantId;

  void publish(Event event) {
    rabbitTemplate.convertAndSend("orders." + tenantId, event);
  }
}
