# ===== 공통 설정 =====
CC      := gcc
CFLAGS  := -O2
LDFLAGS :=
LDLIBS  := -lpaho-mqtt3c -lasound -lcrypto -lpthread -lm

# ===== 소스 / 타겟 =====
RECV_PLAY_SRCS := recv_play.c mqtt_response.c audio_utils.c
RECV_PLAY_OBJS := $(RECV_PLAY_SRCS:.c=.o)
RECV_PLAY_BIN  := recv_play

REC_PUB_SRCS   := rec_pub.c audio_utils.c mqtt_send.c
REC_PUB_OBJS   := $(REC_PUB_SRCS:.c=.o)
REC_PUB_BIN    := rec_pub

# ===== 빌드 규칙 =====
all: $(RECV_PLAY_BIN) $(REC_PUB_BIN)

$(RECV_PLAY_BIN): $(RECV_PLAY_OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LDLIBS)

$(REC_PUB_BIN): $(REC_PUB_OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LDLIBS)

# ===== 청소 =====
clean:
	rm -f $(RECV_PLAY_OBJS) $(REC_PUB_OBJS) $(RECV_PLAY_BIN) $(REC_PUB_BIN)

.PHONY: all clean

