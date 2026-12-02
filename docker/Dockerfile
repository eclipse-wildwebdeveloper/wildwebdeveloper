FROM eclipsecbi/fedora-gtk3-mutter:45-gtk3.24

# Back to root for install
USER 0
RUN dnf -y update && dnf -y install \
	java-25-openjdk-devel git \
    gdk-pixbuf2-modules-extra procps-ng \
    libatomic

RUN curl -L https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.tar.gz | tar -xz 

RUN curl -L https://nodejs.org/dist/v26.14.0/node-v26.14.0-linux-x64.tar.xz | tar -xJ

ENV PATH=/apache-maven-3.9.16/bin:/node-v26.14.0-linux-x64/bin:/usr/lib/jvm/java-25/bin:$PATH
ENV JAVA_HOME=/usr/lib/jvm/java-25

#Back to named user
USER 10001
