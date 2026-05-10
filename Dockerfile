FROM ubuntu:24.04

# Install necessary openjdk versions
RUN apt-get update && apt-get install -y \
    openjdk-21-jre \
    openjdk-17-jre \
    openjdk-11-jre \
    openjdk-8-jre \
    && rm -rf /var/lib/apt/lists/*

#ENTRYPOINT ["top", "-b"]