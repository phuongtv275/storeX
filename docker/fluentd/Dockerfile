FROM fluent/fluentd:v1.16-debian-1

USER root

RUN gem install elasticsearch -v 7.17.11 --no-document \
    && gem install fluent-plugin-elasticsearch -v 5.4.3 --no-document \
    && rm -rf /tmp/* /var/tmp/* /usr/lib/ruby/gems/*/cache/*.gem

USER fluent
