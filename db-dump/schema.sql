--
-- PostgreSQL database dump
--

\restrict 57uhyG0q2hL1fw9HqOYk3eDLwJoz7dGma8Sc99yTK3XZ5drmmtmFeBJKMCHcf6X

-- Dumped from database version 16.15 (Debian 16.15-1.pgdg13+2)
-- Dumped by pg_dump version 16.15 (Debian 16.15-1.pgdg13+2)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: asset_comments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_comments (
    comment_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    user_id bigint NOT NULL,
    purchase_id bigint,
    parent_id bigint,
    rating smallint,
    content text NOT NULL,
    is_author boolean DEFAULT false NOT NULL,
    is_deleted boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT asset_comments_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


--
-- Name: asset_comments_comment_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_comments ALTER COLUMN comment_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_comments_comment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_downloads; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_downloads (
    download_id bigint NOT NULL,
    user_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_downloads_download_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_downloads ALTER COLUMN download_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_downloads_download_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_images (
    image_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    image_url character varying(500) NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_images_image_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_images ALTER COLUMN image_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_images_image_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_license_types; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_license_types (
    license_type_id bigint NOT NULL,
    name character varying(50) NOT NULL,
    can_commercial boolean DEFAULT false NOT NULL,
    can_modify boolean DEFAULT false NOT NULL,
    can_redistribute boolean DEFAULT false NOT NULL,
    require_attribution boolean DEFAULT true NOT NULL,
    is_exclusive boolean DEFAULT false NOT NULL,
    license_url character varying(500),
    description text
);


--
-- Name: asset_license_types_license_type_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_license_types ALTER COLUMN license_type_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_license_types_license_type_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_purchases; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_purchases (
    purchase_id bigint NOT NULL,
    user_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    payment_id bigint,
    price_paid numeric(10,2) DEFAULT 0 NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_purchases_purchase_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_purchases ALTER COLUMN purchase_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_purchases_purchase_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_reports; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_reports (
    report_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    reporter_id bigint NOT NULL,
    admin_id bigint,
    report_type character varying(50) NOT NULL,
    reason text NOT NULL,
    admin_comment text,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    resolved_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_reports_report_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_reports ALTER COLUMN report_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_reports_report_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_sales_stats; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_sales_stats (
    stat_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    date date NOT NULL,
    daily_sales integer DEFAULT 0 NOT NULL,
    daily_revenue numeric(10,2) DEFAULT 0 NOT NULL,
    net_revenue numeric(10,2) DEFAULT 0 NOT NULL,
    daily_views integer DEFAULT 0 NOT NULL,
    daily_likes integer DEFAULT 0 NOT NULL,
    daily_downloads integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_sales_stats_stat_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_sales_stats ALTER COLUMN stat_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_sales_stats_stat_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_tags; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_tags (
    asset_tag_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    tag_id bigint NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: asset_tags_asset_tag_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_tags ALTER COLUMN asset_tag_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_tags_asset_tag_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_versions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.asset_versions (
    version_id bigint NOT NULL,
    asset_id bigint NOT NULL,
    version_number integer NOT NULL,
    version_name character varying(50) NOT NULL,
    file_url character varying(500) NOT NULL,
    file_size bigint DEFAULT 0 NOT NULL,
    change_note text,
    is_current boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    file_name character varying(255)
);


--
-- Name: asset_versions_version_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.asset_versions ALTER COLUMN version_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.asset_versions_version_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: assets; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.assets (
    asset_id bigint NOT NULL,
    user_id bigint NOT NULL,
    category_id bigint,
    license_type_id bigint,
    title character varying(100) NOT NULL,
    description text,
    price numeric(10,2) DEFAULT 0 NOT NULL,
    is_free boolean DEFAULT true NOT NULL,
    asset_type character varying(20) DEFAULT 'SPRITE'::character varying NOT NULL,
    thumbnail_url character varying(500),
    preview_url character varying(500),
    file_format character varying(20) DEFAULT 'PNG'::character varying NOT NULL,
    is_animated boolean DEFAULT false NOT NULL,
    resolution character varying(50) DEFAULT '32x32'::character varying NOT NULL,
    file_size bigint DEFAULT 0 NOT NULL,
    download_count integer DEFAULT 0 NOT NULL,
    view_count integer DEFAULT 0 NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    comment_count integer DEFAULT 0 NOT NULL,
    average_rating numeric(3,2) DEFAULT 0 NOT NULL,
    review_count integer DEFAULT 0 NOT NULL,
    is_featured boolean DEFAULT false NOT NULL,
    palette_data jsonb,
    ai_tags jsonb,
    min_version character varying(20),
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: assets_asset_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.assets ALTER COLUMN asset_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.assets_asset_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: canvas_cooldowns; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.canvas_cooldowns (
    user_id bigint NOT NULL,
    last_placed_at timestamp without time zone NOT NULL
);


--
-- Name: canvas_placements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.canvas_placements (
    placement_id bigint NOT NULL,
    season_id bigint NOT NULL,
    user_id bigint NOT NULL,
    x smallint NOT NULL,
    y smallint NOT NULL,
    color smallint NOT NULL,
    version bigint NOT NULL,
    reverted boolean DEFAULT false NOT NULL,
    placed_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_canvas_placements_color CHECK (((color >= 0) AND (color <= 15))),
    CONSTRAINT chk_canvas_placements_xy CHECK ((((x >= 0) AND (x <= 63)) AND ((y >= 0) AND (y <= 63))))
);


--
-- Name: canvas_placements_placement_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.canvas_placements ALTER COLUMN placement_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.canvas_placements_placement_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: canvas_seasons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.canvas_seasons (
    season_id bigint NOT NULL,
    starts_at timestamp without time zone NOT NULL,
    ends_at timestamp without time zone NOT NULL,
    board bytea NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    closed_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_canvas_seasons_board CHECK ((octet_length(board) = 4096)),
    CONSTRAINT chk_canvas_seasons_period CHECK ((ends_at > starts_at))
);


--
-- Name: canvas_seasons_season_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.canvas_seasons ALTER COLUMN season_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.canvas_seasons_season_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: categories; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.categories (
    category_id bigint NOT NULL,
    parent_id bigint,
    name character varying(50) NOT NULL,
    type character varying(20) NOT NULL,
    sort_order integer,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: categories_category_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.categories ALTER COLUMN category_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.categories_category_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: challenge_entries; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.challenge_entries (
    entry_id bigint NOT NULL,
    challenge_id bigint NOT NULL,
    user_id bigint NOT NULL,
    post_id bigint NOT NULL,
    final_rank smallint,
    final_like_count integer,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_challenge_entries_rank CHECK (((final_rank IS NULL) OR ((final_rank >= 1) AND (final_rank <= 3))))
);


--
-- Name: challenge_entries_entry_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.challenge_entries ALTER COLUMN entry_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.challenge_entries_entry_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: challenge_topics; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.challenge_topics (
    topic_id bigint NOT NULL,
    topic character varying(50) NOT NULL,
    description character varying(300),
    sort_order integer DEFAULT 0 NOT NULL,
    used_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    source character varying(10) DEFAULT 'SEED'::character varying NOT NULL,
    status character varying(10) DEFAULT 'ACTIVE'::character varying NOT NULL,
    CONSTRAINT chk_challenge_topics_source CHECK (((source)::text = ANY ((ARRAY['SEED'::character varying, 'AI'::character varying, 'ADMIN'::character varying])::text[]))),
    CONSTRAINT chk_challenge_topics_status CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'DISABLED'::character varying])::text[])))
);


--
-- Name: challenge_topics_topic_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.challenge_topics ALTER COLUMN topic_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.challenge_topics_topic_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: challenges; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.challenges (
    challenge_id bigint NOT NULL,
    topic character varying(50) NOT NULL,
    description character varying(300),
    starts_at timestamp without time zone NOT NULL,
    ends_at timestamp without time zone NOT NULL,
    judged_at timestamp without time zone,
    winner_count smallint DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_challenges_period CHECK ((ends_at > starts_at))
);


--
-- Name: challenges_challenge_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.challenges ALTER COLUMN challenge_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.challenges_challenge_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: chat_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_messages (
    message_id bigint NOT NULL,
    room_id bigint NOT NULL,
    sender_id bigint NOT NULL,
    content text NOT NULL,
    is_read boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_chat_messages_content_length CHECK ((char_length(content) <= 2000))
);


--
-- Name: chat_messages_message_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.chat_messages ALTER COLUMN message_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.chat_messages_message_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: chat_rooms; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_rooms (
    room_id bigint NOT NULL,
    commission_id bigint NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: chat_rooms_room_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.chat_rooms ALTER COLUMN room_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.chat_rooms_room_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_applications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_applications (
    application_id bigint NOT NULL,
    request_post_id bigint NOT NULL,
    artist_id bigint NOT NULL,
    message text,
    proposed_price numeric(10,2),
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: commission_applications_application_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_applications ALTER COLUMN application_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_applications_application_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_files; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_files (
    file_id bigint NOT NULL,
    commission_id bigint NOT NULL,
    uploader_id bigint NOT NULL,
    file_type character varying(20),
    file_url character varying(500) NOT NULL,
    file_name character varying(200) NOT NULL,
    file_size bigint,
    is_public boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: commission_files_file_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_files ALTER COLUMN file_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_files_file_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_preview_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_preview_images (
    preview_image_id bigint NOT NULL,
    commission_id bigint NOT NULL,
    image_url character varying(500) NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    source_file_id bigint
);


--
-- Name: commission_preview_images_preview_image_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_preview_images ALTER COLUMN preview_image_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_preview_images_preview_image_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_rates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_rates (
    rate_id integer NOT NULL,
    policy_name character varying(50) NOT NULL,
    fee_percent numeric(5,2) NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    start_date date NOT NULL,
    end_date date
);


--
-- Name: commission_rates_rate_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_rates ALTER COLUMN rate_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_rates_rate_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_reviews; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_reviews (
    review_id bigint NOT NULL,
    commission_id bigint NOT NULL,
    reviewer_id bigint NOT NULL,
    artist_id bigint NOT NULL,
    rating smallint NOT NULL,
    content text,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT commission_reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


--
-- Name: commission_reviews_review_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_reviews ALTER COLUMN review_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_reviews_review_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_service_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_service_images (
    image_id bigint NOT NULL,
    service_id bigint NOT NULL,
    image_url character varying(500) NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: commission_service_images_image_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_service_images ALTER COLUMN image_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_service_images_image_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_service_options; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_service_options (
    option_id bigint NOT NULL,
    service_id bigint NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    extra_price numeric(10,2) DEFAULT 0 NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL
);


--
-- Name: commission_service_options_option_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_service_options ALTER COLUMN option_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_service_options_option_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commission_services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commission_services (
    service_id bigint NOT NULL,
    artist_id bigint NOT NULL,
    title character varying(100) NOT NULL,
    description text,
    service_type character varying(20) NOT NULL,
    base_price numeric(10,2),
    price_min numeric(10,2),
    price_max numeric(10,2),
    estimated_days integer,
    status character varying(20) DEFAULT 'OPEN'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    category character varying(30) DEFAULT '기타'::character varying NOT NULL
);


--
-- Name: commission_services_service_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commission_services ALTER COLUMN service_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commission_services_service_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: commissions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commissions (
    commission_id bigint NOT NULL,
    commission_type character varying(20) NOT NULL,
    client_id bigint NOT NULL,
    artist_id bigint NOT NULL,
    service_id bigint,
    request_post_id bigint,
    application_id bigint,
    payment_id bigint,
    agreed_price numeric(10,2) NOT NULL,
    agreed_deadline date,
    status character varying(20) DEFAULT 'IN_PROGRESS'::character varying NOT NULL,
    file_url character varying(500),
    completed_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    preview_url character varying(500),
    title character varying(200),
    description text,
    review_requested_at timestamp without time zone,
    cancelled_at timestamp without time zone
);


--
-- Name: commissions_commission_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.commissions ALTER COLUMN commission_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.commissions_commission_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: email_verification_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.email_verification_tokens (
    token_id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    used_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: email_verification_tokens_token_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.email_verification_tokens ALTER COLUMN token_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.email_verification_tokens_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: favorites; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.favorites (
    favorite_id bigint NOT NULL,
    user_id bigint NOT NULL,
    target_id bigint NOT NULL,
    target_type character varying(20) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: favorites_favorite_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.favorites ALTER COLUMN favorite_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.favorites_favorite_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: follows; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.follows (
    follow_id bigint NOT NULL,
    follower_id bigint NOT NULL,
    following_id bigint NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: follows_follow_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.follows ALTER COLUMN follow_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.follows_follow_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: frames; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.frames (
    frame_id bigint NOT NULL,
    project_id bigint NOT NULL,
    frame_order integer DEFAULT 0 NOT NULL,
    duration integer DEFAULT 100 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: frames_frame_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.frames ALTER COLUMN frame_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.frames_frame_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: gallery_comments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.gallery_comments (
    comment_id bigint NOT NULL,
    post_id bigint NOT NULL,
    user_id bigint NOT NULL,
    parent_id bigint,
    depth integer DEFAULT 0 NOT NULL,
    content text NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    is_deleted boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: gallery_comments_comment_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.gallery_comments ALTER COLUMN comment_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.gallery_comments_comment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: gallery_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.gallery_images (
    image_id bigint NOT NULL,
    post_id bigint NOT NULL,
    image_url character varying(500) NOT NULL,
    file_name character varying(255),
    file_size integer,
    width integer,
    height integer,
    mime_type character varying(50),
    sort_order integer DEFAULT 0 NOT NULL,
    is_thumbnail boolean DEFAULT false NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: gallery_images_image_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.gallery_images ALTER COLUMN image_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.gallery_images_image_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: gallery_posts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.gallery_posts (
    post_id bigint NOT NULL,
    user_id bigint NOT NULL,
    project_id bigint,
    category_id bigint,
    origin_post_id bigint,
    title character varying(100) NOT NULL,
    description text,
    thumbnail_url character varying(500),
    gallery_type character varying(20) DEFAULT 'FREE'::character varying NOT NULL,
    visibility character varying(20) DEFAULT 'PUBLIC'::character varying NOT NULL,
    view_count integer DEFAULT 0 NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    comment_count integer DEFAULT 0 NOT NULL,
    is_editable boolean DEFAULT false NOT NULL,
    remix_count integer DEFAULT 0 NOT NULL,
    is_collaborative boolean DEFAULT false NOT NULL,
    palette_data jsonb,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    deleted_at timestamp without time zone,
    file_url character varying(500),
    canvas_width integer,
    canvas_height integer,
    dedicated_visibility jsonb,
    CONSTRAINT chk_gallery_posts_canvas_height_positive CHECK (((canvas_height IS NULL) OR (canvas_height > 0))),
    CONSTRAINT chk_gallery_posts_canvas_width_positive CHECK (((canvas_width IS NULL) OR (canvas_width > 0)))
);


--
-- Name: gallery_posts_post_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.gallery_posts ALTER COLUMN post_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.gallery_posts_post_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: gallery_reports; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.gallery_reports (
    report_id bigint NOT NULL,
    post_id bigint NOT NULL,
    reporter_id bigint NOT NULL,
    admin_id bigint,
    report_type character varying(50) NOT NULL,
    reason text NOT NULL,
    admin_comment text,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    resolved_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: gallery_reports_report_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.gallery_reports ALTER COLUMN report_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.gallery_reports_report_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: layers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.layers (
    layer_id bigint NOT NULL,
    name character varying(50) NOT NULL,
    layer_order integer DEFAULT 0 NOT NULL,
    blend_mode character varying(20) DEFAULT 'NORMAL'::character varying NOT NULL,
    is_locked boolean DEFAULT false NOT NULL,
    is_visible boolean DEFAULT true NOT NULL,
    opacity double precision DEFAULT 1.0 NOT NULL,
    file_url character varying(500),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    frame_id bigint NOT NULL
);


--
-- Name: layers_layer_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.layers ALTER COLUMN layer_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.layers_layer_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: likes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.likes (
    like_id bigint NOT NULL,
    user_id bigint NOT NULL,
    target_id bigint NOT NULL,
    target_type character varying(20) NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: likes_like_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.likes ALTER COLUMN like_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.likes_like_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notifications (
    notification_id bigint NOT NULL,
    user_id bigint NOT NULL,
    sender_id bigint,
    type character varying(50) NOT NULL,
    title character varying(100) NOT NULL,
    message text,
    target_id bigint,
    target_type character varying(20),
    is_read boolean DEFAULT false NOT NULL,
    read_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: notifications_notification_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.notifications ALTER COLUMN notification_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.notifications_notification_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: palettes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.palettes (
    palette_id bigint NOT NULL,
    user_id bigint,
    name character varying(50) NOT NULL,
    description character varying(500),
    colors jsonb NOT NULL,
    color_count integer NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_palettes_color_count CHECK (((color_count >= 2) AND (color_count <= 256)))
);


--
-- Name: palettes_palette_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.palettes ALTER COLUMN palette_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.palettes_palette_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: password_reset_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.password_reset_tokens (
    token_id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    used_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: password_reset_tokens_token_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.password_reset_tokens ALTER COLUMN token_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.password_reset_tokens_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: payments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.payments (
    payment_id bigint NOT NULL,
    user_id bigint NOT NULL,
    payment_key character varying(255),
    amount numeric(10,2) NOT NULL,
    tax_amount numeric(10,2),
    total_commission numeric(10,2) DEFAULT 0 NOT NULL,
    method character varying(50) NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    order_id character varying(64)
);


--
-- Name: payments_payment_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.payments ALTER COLUMN payment_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.payments_payment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: post_collaborators; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.post_collaborators (
    collaborator_id bigint NOT NULL,
    post_id bigint NOT NULL,
    user_id bigint NOT NULL,
    role character varying(50),
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: post_collaborators_collaborator_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.post_collaborators ALTER COLUMN collaborator_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.post_collaborators_collaborator_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: post_tags; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.post_tags (
    post_tag_id bigint NOT NULL,
    post_id bigint NOT NULL,
    tag_id bigint NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: post_tags_post_tag_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.post_tags ALTER COLUMN post_tag_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.post_tags_post_tag_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: profiles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.profiles (
    profile_id bigint NOT NULL,
    user_id bigint NOT NULL,
    nickname character varying(50) NOT NULL,
    bio character varying(255),
    website_url character varying(255),
    profile_image_url character varying(500),
    follower_count integer DEFAULT 0 NOT NULL,
    following_count integer DEFAULT 0 NOT NULL,
    is_public boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    banner_url character varying(500)
);


--
-- Name: profiles_profile_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.profiles ALTER COLUMN profile_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.profiles_profile_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: project_members; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.project_members (
    member_id bigint NOT NULL,
    project_id bigint NOT NULL,
    user_id bigint NOT NULL,
    inviter_id bigint,
    permission character varying(20) DEFAULT 'VIEW'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: project_members_member_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.project_members ALTER COLUMN member_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.project_members_member_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: projects; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.projects (
    project_id bigint NOT NULL,
    user_id bigint NOT NULL,
    title character varying(100) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    width integer DEFAULT 32 NOT NULL,
    height integer DEFAULT 32 NOT NULL,
    background_color character varying(10),
    file_url character varying(500),
    thumbnail_url character varying(500),
    last_accessed_at timestamp without time zone,
    is_public boolean DEFAULT false NOT NULL,
    ai_analyzed boolean DEFAULT false NOT NULL,
    palette_data jsonb,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    has_external_image boolean DEFAULT false NOT NULL
);


--
-- Name: projects_project_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.projects ALTER COLUMN project_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.projects_project_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: refresh_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.refresh_tokens (
    token_id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(255) NOT NULL,
    user_agent character varying(255),
    ip_address character varying(45),
    expires_at timestamp without time zone NOT NULL,
    revoked_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: refresh_tokens_token_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.refresh_tokens ALTER COLUMN token_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.refresh_tokens_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: request_post_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.request_post_images (
    image_id bigint NOT NULL,
    request_post_id bigint NOT NULL,
    image_url character varying(500) NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: request_post_images_image_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.request_post_images ALTER COLUMN image_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.request_post_images_image_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: request_posts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.request_posts (
    request_post_id bigint NOT NULL,
    client_id bigint NOT NULL,
    title character varying(100) NOT NULL,
    description text,
    budget_min numeric(10,2),
    budget_max numeric(10,2),
    deadline date,
    status character varying(20) DEFAULT 'OPEN'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: request_posts_request_post_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.request_posts ALTER COLUMN request_post_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.request_posts_request_post_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: settlements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.settlements (
    settlement_id bigint NOT NULL,
    user_id bigint NOT NULL,
    source_type character varying(20) NOT NULL,
    target_month date NOT NULL,
    total_amount numeric(12,2) NOT NULL,
    total_fee numeric(12,2) NOT NULL,
    payout_amount numeric(12,2) NOT NULL,
    status character varying(20) DEFAULT 'WAITING'::character varying NOT NULL,
    settlement_notes text,
    paid_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: settlements_settlement_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.settlements ALTER COLUMN settlement_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.settlements_settlement_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: tags; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.tags (
    tag_id bigint NOT NULL,
    tag_name character varying(50) NOT NULL,
    post_count integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL
);


--
-- Name: tags_tag_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.tags ALTER COLUMN tag_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.tags_tag_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: user_blocks; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_blocks (
    block_id bigint NOT NULL,
    user_id bigint NOT NULL,
    block_type character varying(20) NOT NULL,
    target_user_id bigint,
    target_tag character varying(100),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_user_block_target CHECK (((((block_type)::text = 'USER'::text) AND (target_user_id IS NOT NULL) AND (target_tag IS NULL)) OR (((block_type)::text = 'TAG'::text) AND (target_tag IS NOT NULL) AND (target_user_id IS NULL))))
);


--
-- Name: user_blocks_block_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.user_blocks ALTER COLUMN block_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.user_blocks_block_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    user_id bigint NOT NULL,
    email character varying(100) NOT NULL,
    password_hash character varying(255),
    role character varying(20) DEFAULT 'USER'::character varying NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    email_verified boolean DEFAULT false NOT NULL,
    social_id character varying(255),
    social_provider character varying(20),
    last_login_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    updated_at timestamp without time zone DEFAULT now() NOT NULL,
    deleted_at timestamp without time zone
);


--
-- Name: users_user_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.users ALTER COLUMN user_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.users_user_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: asset_comments asset_comments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_comments
    ADD CONSTRAINT asset_comments_pkey PRIMARY KEY (comment_id);


--
-- Name: asset_downloads asset_downloads_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_downloads
    ADD CONSTRAINT asset_downloads_pkey PRIMARY KEY (download_id);


--
-- Name: asset_downloads asset_downloads_user_id_asset_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_downloads
    ADD CONSTRAINT asset_downloads_user_id_asset_id_key UNIQUE (user_id, asset_id);


--
-- Name: asset_images asset_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_images
    ADD CONSTRAINT asset_images_pkey PRIMARY KEY (image_id);


--
-- Name: asset_license_types asset_license_types_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_license_types
    ADD CONSTRAINT asset_license_types_pkey PRIMARY KEY (license_type_id);


--
-- Name: asset_purchases asset_purchases_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_purchases
    ADD CONSTRAINT asset_purchases_pkey PRIMARY KEY (purchase_id);


--
-- Name: asset_reports asset_reports_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_reports
    ADD CONSTRAINT asset_reports_pkey PRIMARY KEY (report_id);


--
-- Name: asset_sales_stats asset_sales_stats_asset_id_date_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_sales_stats
    ADD CONSTRAINT asset_sales_stats_asset_id_date_key UNIQUE (asset_id, date);


--
-- Name: asset_sales_stats asset_sales_stats_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_sales_stats
    ADD CONSTRAINT asset_sales_stats_pkey PRIMARY KEY (stat_id);


--
-- Name: asset_tags asset_tags_asset_id_tag_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_tags
    ADD CONSTRAINT asset_tags_asset_id_tag_id_key UNIQUE (asset_id, tag_id);


--
-- Name: asset_tags asset_tags_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_tags
    ADD CONSTRAINT asset_tags_pkey PRIMARY KEY (asset_tag_id);


--
-- Name: asset_versions asset_versions_asset_id_version_number_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_versions
    ADD CONSTRAINT asset_versions_asset_id_version_number_key UNIQUE (asset_id, version_number);


--
-- Name: asset_versions asset_versions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_versions
    ADD CONSTRAINT asset_versions_pkey PRIMARY KEY (version_id);


--
-- Name: assets assets_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_pkey PRIMARY KEY (asset_id);


--
-- Name: canvas_cooldowns canvas_cooldowns_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_cooldowns
    ADD CONSTRAINT canvas_cooldowns_pkey PRIMARY KEY (user_id);


--
-- Name: canvas_placements canvas_placements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_placements
    ADD CONSTRAINT canvas_placements_pkey PRIMARY KEY (placement_id);


--
-- Name: canvas_seasons canvas_seasons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_seasons
    ADD CONSTRAINT canvas_seasons_pkey PRIMARY KEY (season_id);


--
-- Name: categories categories_name_type_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_name_type_key UNIQUE (name, type);


--
-- Name: categories categories_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_pkey PRIMARY KEY (category_id);


--
-- Name: challenge_entries challenge_entries_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_entries
    ADD CONSTRAINT challenge_entries_pkey PRIMARY KEY (entry_id);


--
-- Name: challenge_topics challenge_topics_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_topics
    ADD CONSTRAINT challenge_topics_pkey PRIMARY KEY (topic_id);


--
-- Name: challenges challenges_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT challenges_pkey PRIMARY KEY (challenge_id);


--
-- Name: chat_messages chat_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_messages
    ADD CONSTRAINT chat_messages_pkey PRIMARY KEY (message_id);


--
-- Name: chat_rooms chat_rooms_commission_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_rooms
    ADD CONSTRAINT chat_rooms_commission_id_key UNIQUE (commission_id);


--
-- Name: chat_rooms chat_rooms_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_rooms
    ADD CONSTRAINT chat_rooms_pkey PRIMARY KEY (room_id);


--
-- Name: commission_applications commission_applications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_applications
    ADD CONSTRAINT commission_applications_pkey PRIMARY KEY (application_id);


--
-- Name: commission_applications commission_applications_request_post_id_artist_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_applications
    ADD CONSTRAINT commission_applications_request_post_id_artist_id_key UNIQUE (request_post_id, artist_id);


--
-- Name: commission_files commission_files_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_files
    ADD CONSTRAINT commission_files_pkey PRIMARY KEY (file_id);


--
-- Name: commission_preview_images commission_preview_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_preview_images
    ADD CONSTRAINT commission_preview_images_pkey PRIMARY KEY (preview_image_id);


--
-- Name: commission_rates commission_rates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_rates
    ADD CONSTRAINT commission_rates_pkey PRIMARY KEY (rate_id);


--
-- Name: commission_reviews commission_reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_reviews
    ADD CONSTRAINT commission_reviews_pkey PRIMARY KEY (review_id);


--
-- Name: commission_service_images commission_service_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_service_images
    ADD CONSTRAINT commission_service_images_pkey PRIMARY KEY (image_id);


--
-- Name: commission_service_options commission_service_options_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_service_options
    ADD CONSTRAINT commission_service_options_pkey PRIMARY KEY (option_id);


--
-- Name: commission_services commission_services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_services
    ADD CONSTRAINT commission_services_pkey PRIMARY KEY (service_id);


--
-- Name: commissions commissions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_pkey PRIMARY KEY (commission_id);


--
-- Name: email_verification_tokens email_verification_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_verification_tokens
    ADD CONSTRAINT email_verification_tokens_pkey PRIMARY KEY (token_id);


--
-- Name: email_verification_tokens email_verification_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_verification_tokens
    ADD CONSTRAINT email_verification_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: favorites favorites_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorites
    ADD CONSTRAINT favorites_pkey PRIMARY KEY (favorite_id);


--
-- Name: favorites favorites_user_id_target_id_target_type_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorites
    ADD CONSTRAINT favorites_user_id_target_id_target_type_key UNIQUE (user_id, target_id, target_type);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: follows follows_follower_id_following_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.follows
    ADD CONSTRAINT follows_follower_id_following_id_key UNIQUE (follower_id, following_id);


--
-- Name: follows follows_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.follows
    ADD CONSTRAINT follows_pkey PRIMARY KEY (follow_id);


--
-- Name: frames frames_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.frames
    ADD CONSTRAINT frames_pkey PRIMARY KEY (frame_id);


--
-- Name: gallery_comments gallery_comments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_comments
    ADD CONSTRAINT gallery_comments_pkey PRIMARY KEY (comment_id);


--
-- Name: gallery_images gallery_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_images
    ADD CONSTRAINT gallery_images_pkey PRIMARY KEY (image_id);


--
-- Name: gallery_posts gallery_posts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_posts
    ADD CONSTRAINT gallery_posts_pkey PRIMARY KEY (post_id);


--
-- Name: gallery_reports gallery_reports_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_reports
    ADD CONSTRAINT gallery_reports_pkey PRIMARY KEY (report_id);


--
-- Name: layers layers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.layers
    ADD CONSTRAINT layers_pkey PRIMARY KEY (layer_id);


--
-- Name: likes likes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.likes
    ADD CONSTRAINT likes_pkey PRIMARY KEY (like_id);


--
-- Name: likes likes_user_id_target_id_target_type_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.likes
    ADD CONSTRAINT likes_user_id_target_id_target_type_key UNIQUE (user_id, target_id, target_type);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (notification_id);


--
-- Name: palettes palettes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.palettes
    ADD CONSTRAINT palettes_pkey PRIMARY KEY (palette_id);


--
-- Name: password_reset_tokens password_reset_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_pkey PRIMARY KEY (token_id);


--
-- Name: password_reset_tokens password_reset_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (payment_id);


--
-- Name: post_collaborators post_collaborators_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_collaborators
    ADD CONSTRAINT post_collaborators_pkey PRIMARY KEY (collaborator_id);


--
-- Name: post_collaborators post_collaborators_post_id_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_collaborators
    ADD CONSTRAINT post_collaborators_post_id_user_id_key UNIQUE (post_id, user_id);


--
-- Name: post_tags post_tags_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_tags
    ADD CONSTRAINT post_tags_pkey PRIMARY KEY (post_tag_id);


--
-- Name: post_tags post_tags_post_id_tag_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_tags
    ADD CONSTRAINT post_tags_post_id_tag_id_key UNIQUE (post_id, tag_id);


--
-- Name: profiles profiles_nickname_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_nickname_key UNIQUE (nickname);


--
-- Name: profiles profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_pkey PRIMARY KEY (profile_id);


--
-- Name: profiles profiles_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_user_id_key UNIQUE (user_id);


--
-- Name: project_members project_members_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.project_members
    ADD CONSTRAINT project_members_pkey PRIMARY KEY (member_id);


--
-- Name: project_members project_members_project_id_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.project_members
    ADD CONSTRAINT project_members_project_id_user_id_key UNIQUE (project_id, user_id);


--
-- Name: projects projects_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.projects
    ADD CONSTRAINT projects_pkey PRIMARY KEY (project_id);


--
-- Name: refresh_tokens refresh_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (token_id);


--
-- Name: refresh_tokens refresh_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: request_post_images request_post_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.request_post_images
    ADD CONSTRAINT request_post_images_pkey PRIMARY KEY (image_id);


--
-- Name: request_posts request_posts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.request_posts
    ADD CONSTRAINT request_posts_pkey PRIMARY KEY (request_post_id);


--
-- Name: settlements settlements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.settlements
    ADD CONSTRAINT settlements_pkey PRIMARY KEY (settlement_id);


--
-- Name: tags tags_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tags
    ADD CONSTRAINT tags_pkey PRIMARY KEY (tag_id);


--
-- Name: tags tags_tag_name_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tags
    ADD CONSTRAINT tags_tag_name_key UNIQUE (tag_name);


--
-- Name: commission_reviews uk_commission_reviews_commission; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_reviews
    ADD CONSTRAINT uk_commission_reviews_commission UNIQUE (commission_id);


--
-- Name: canvas_seasons uq_canvas_seasons_starts_at; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_seasons
    ADD CONSTRAINT uq_canvas_seasons_starts_at UNIQUE (starts_at);


--
-- Name: challenge_entries uq_challenge_entries_user; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_entries
    ADD CONSTRAINT uq_challenge_entries_user UNIQUE (challenge_id, user_id);


--
-- Name: challenges uq_challenges_starts_at; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenges
    ADD CONSTRAINT uq_challenges_starts_at UNIQUE (starts_at);


--
-- Name: user_blocks user_blocks_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_blocks
    ADD CONSTRAINT user_blocks_pkey PRIMARY KEY (block_id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_asset_downloads_asset; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_asset_downloads_asset ON public.asset_downloads USING btree (asset_id);


--
-- Name: idx_canvas_placements_season_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_canvas_placements_season_time ON public.canvas_placements USING btree (season_id, placed_at);


--
-- Name: idx_canvas_placements_season_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_canvas_placements_season_user ON public.canvas_placements USING btree (season_id, user_id);


--
-- Name: idx_challenge_entries_post; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_challenge_entries_post ON public.challenge_entries USING btree (post_id);


--
-- Name: idx_chat_messages_room_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_chat_messages_room_created ON public.chat_messages USING btree (room_id, created_at);


--
-- Name: idx_commission_preview_images_commission; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_commission_preview_images_commission ON public.commission_preview_images USING btree (commission_id, sort_order);


--
-- Name: idx_commission_preview_images_source_file; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_commission_preview_images_source_file ON public.commission_preview_images USING btree (source_file_id);


--
-- Name: idx_commission_reviews_artist; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_commission_reviews_artist ON public.commission_reviews USING btree (artist_id, created_at DESC);


--
-- Name: idx_commission_services_status_category; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_commission_services_status_category ON public.commission_services USING btree (status, category);


--
-- Name: idx_email_verification_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_email_verification_user ON public.email_verification_tokens USING btree (user_id);


--
-- Name: idx_likes_type_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_likes_type_created ON public.likes USING btree (target_type, created_at);


--
-- Name: idx_notifications_unread; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_unread ON public.notifications USING btree (user_id) WHERE (is_read = false);


--
-- Name: idx_notifications_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_user_created ON public.notifications USING btree (user_id, notification_id DESC);


--
-- Name: idx_palettes_status_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_palettes_status_created ON public.palettes USING btree (status, created_at DESC);


--
-- Name: idx_palettes_status_likes; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_palettes_status_likes ON public.palettes USING btree (status, like_count DESC);


--
-- Name: idx_palettes_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_palettes_user ON public.palettes USING btree (user_id);


--
-- Name: idx_password_reset_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_user ON public.password_reset_tokens USING btree (user_id);


--
-- Name: idx_user_blocks_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_blocks_user_id ON public.user_blocks USING btree (user_id);


--
-- Name: uq_asset_purchases_active; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_asset_purchases_active ON public.asset_purchases USING btree (user_id, asset_id) WHERE ((status)::text = 'ACTIVE'::text);


--
-- Name: uq_canvas_seasons_open; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_canvas_seasons_open ON public.canvas_seasons USING btree (((closed_at IS NULL))) WHERE (closed_at IS NULL);


--
-- Name: uq_challenge_topics_topic_norm; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_challenge_topics_topic_norm ON public.challenge_topics USING btree (lower(regexp_replace((topic)::text, '\s'::text, ''::text, 'g'::text)));


--
-- Name: uq_commissions_payment_id; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_commissions_payment_id ON public.commissions USING btree (payment_id) WHERE (payment_id IS NOT NULL);


--
-- Name: uq_payments_order_id; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_payments_order_id ON public.payments USING btree (order_id) WHERE (order_id IS NOT NULL);


--
-- Name: uq_user_block_tag; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_user_block_tag ON public.user_blocks USING btree (user_id, target_tag) WHERE ((block_type)::text = 'TAG'::text);


--
-- Name: uq_user_block_user; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_user_block_user ON public.user_blocks USING btree (user_id, target_user_id) WHERE ((block_type)::text = 'USER'::text);


--
-- Name: asset_comments asset_comments_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_comments
    ADD CONSTRAINT asset_comments_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_comments asset_comments_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_comments
    ADD CONSTRAINT asset_comments_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.asset_comments(comment_id);


--
-- Name: asset_comments asset_comments_purchase_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_comments
    ADD CONSTRAINT asset_comments_purchase_id_fkey FOREIGN KEY (purchase_id) REFERENCES public.asset_purchases(purchase_id);


--
-- Name: asset_comments asset_comments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_comments
    ADD CONSTRAINT asset_comments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: asset_downloads asset_downloads_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_downloads
    ADD CONSTRAINT asset_downloads_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id) ON DELETE CASCADE;


--
-- Name: asset_downloads asset_downloads_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_downloads
    ADD CONSTRAINT asset_downloads_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- Name: asset_images asset_images_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_images
    ADD CONSTRAINT asset_images_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_purchases asset_purchases_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_purchases
    ADD CONSTRAINT asset_purchases_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_purchases asset_purchases_payment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_purchases
    ADD CONSTRAINT asset_purchases_payment_id_fkey FOREIGN KEY (payment_id) REFERENCES public.payments(payment_id);


--
-- Name: asset_purchases asset_purchases_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_purchases
    ADD CONSTRAINT asset_purchases_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: asset_reports asset_reports_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_reports
    ADD CONSTRAINT asset_reports_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.users(user_id);


--
-- Name: asset_reports asset_reports_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_reports
    ADD CONSTRAINT asset_reports_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_reports asset_reports_reporter_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_reports
    ADD CONSTRAINT asset_reports_reporter_id_fkey FOREIGN KEY (reporter_id) REFERENCES public.users(user_id);


--
-- Name: asset_sales_stats asset_sales_stats_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_sales_stats
    ADD CONSTRAINT asset_sales_stats_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_tags asset_tags_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_tags
    ADD CONSTRAINT asset_tags_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: asset_tags asset_tags_tag_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_tags
    ADD CONSTRAINT asset_tags_tag_id_fkey FOREIGN KEY (tag_id) REFERENCES public.tags(tag_id);


--
-- Name: asset_versions asset_versions_asset_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.asset_versions
    ADD CONSTRAINT asset_versions_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);


--
-- Name: assets assets_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.categories(category_id);


--
-- Name: assets assets_license_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_license_type_id_fkey FOREIGN KEY (license_type_id) REFERENCES public.asset_license_types(license_type_id);


--
-- Name: assets assets_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: canvas_cooldowns canvas_cooldowns_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_cooldowns
    ADD CONSTRAINT canvas_cooldowns_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- Name: canvas_placements canvas_placements_season_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_placements
    ADD CONSTRAINT canvas_placements_season_id_fkey FOREIGN KEY (season_id) REFERENCES public.canvas_seasons(season_id) ON DELETE CASCADE;


--
-- Name: canvas_placements canvas_placements_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.canvas_placements
    ADD CONSTRAINT canvas_placements_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: categories categories_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.categories(category_id);


--
-- Name: challenge_entries challenge_entries_challenge_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_entries
    ADD CONSTRAINT challenge_entries_challenge_id_fkey FOREIGN KEY (challenge_id) REFERENCES public.challenges(challenge_id) ON DELETE CASCADE;


--
-- Name: challenge_entries challenge_entries_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_entries
    ADD CONSTRAINT challenge_entries_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id) ON DELETE CASCADE;


--
-- Name: challenge_entries challenge_entries_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.challenge_entries
    ADD CONSTRAINT challenge_entries_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: chat_messages chat_messages_room_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_messages
    ADD CONSTRAINT chat_messages_room_id_fkey FOREIGN KEY (room_id) REFERENCES public.chat_rooms(room_id);


--
-- Name: chat_messages chat_messages_sender_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_messages
    ADD CONSTRAINT chat_messages_sender_id_fkey FOREIGN KEY (sender_id) REFERENCES public.users(user_id);


--
-- Name: chat_rooms chat_rooms_commission_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_rooms
    ADD CONSTRAINT chat_rooms_commission_id_fkey FOREIGN KEY (commission_id) REFERENCES public.commissions(commission_id);


--
-- Name: commission_applications commission_applications_artist_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_applications
    ADD CONSTRAINT commission_applications_artist_id_fkey FOREIGN KEY (artist_id) REFERENCES public.users(user_id);


--
-- Name: commission_applications commission_applications_request_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_applications
    ADD CONSTRAINT commission_applications_request_post_id_fkey FOREIGN KEY (request_post_id) REFERENCES public.request_posts(request_post_id);


--
-- Name: commission_files commission_files_commission_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_files
    ADD CONSTRAINT commission_files_commission_id_fkey FOREIGN KEY (commission_id) REFERENCES public.commissions(commission_id);


--
-- Name: commission_files commission_files_uploader_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_files
    ADD CONSTRAINT commission_files_uploader_id_fkey FOREIGN KEY (uploader_id) REFERENCES public.users(user_id);


--
-- Name: commission_preview_images commission_preview_images_commission_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_preview_images
    ADD CONSTRAINT commission_preview_images_commission_id_fkey FOREIGN KEY (commission_id) REFERENCES public.commissions(commission_id) ON DELETE CASCADE;


--
-- Name: commission_preview_images commission_preview_images_source_file_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_preview_images
    ADD CONSTRAINT commission_preview_images_source_file_id_fkey FOREIGN KEY (source_file_id) REFERENCES public.commission_files(file_id) ON DELETE CASCADE;


--
-- Name: commission_reviews commission_reviews_artist_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_reviews
    ADD CONSTRAINT commission_reviews_artist_id_fkey FOREIGN KEY (artist_id) REFERENCES public.users(user_id);


--
-- Name: commission_reviews commission_reviews_commission_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_reviews
    ADD CONSTRAINT commission_reviews_commission_id_fkey FOREIGN KEY (commission_id) REFERENCES public.commissions(commission_id);


--
-- Name: commission_reviews commission_reviews_reviewer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_reviews
    ADD CONSTRAINT commission_reviews_reviewer_id_fkey FOREIGN KEY (reviewer_id) REFERENCES public.users(user_id);


--
-- Name: commission_service_images commission_service_images_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_service_images
    ADD CONSTRAINT commission_service_images_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.commission_services(service_id);


--
-- Name: commission_service_options commission_service_options_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_service_options
    ADD CONSTRAINT commission_service_options_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.commission_services(service_id);


--
-- Name: commission_services commission_services_artist_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commission_services
    ADD CONSTRAINT commission_services_artist_id_fkey FOREIGN KEY (artist_id) REFERENCES public.users(user_id);


--
-- Name: commissions commissions_application_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_application_id_fkey FOREIGN KEY (application_id) REFERENCES public.commission_applications(application_id);


--
-- Name: commissions commissions_artist_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_artist_id_fkey FOREIGN KEY (artist_id) REFERENCES public.users(user_id);


--
-- Name: commissions commissions_client_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_client_id_fkey FOREIGN KEY (client_id) REFERENCES public.users(user_id);


--
-- Name: commissions commissions_payment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_payment_id_fkey FOREIGN KEY (payment_id) REFERENCES public.payments(payment_id);


--
-- Name: commissions commissions_request_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_request_post_id_fkey FOREIGN KEY (request_post_id) REFERENCES public.request_posts(request_post_id);


--
-- Name: commissions commissions_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commissions
    ADD CONSTRAINT commissions_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.commission_services(service_id);


--
-- Name: email_verification_tokens email_verification_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.email_verification_tokens
    ADD CONSTRAINT email_verification_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: favorites favorites_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.favorites
    ADD CONSTRAINT favorites_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: follows follows_follower_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.follows
    ADD CONSTRAINT follows_follower_id_fkey FOREIGN KEY (follower_id) REFERENCES public.users(user_id);


--
-- Name: follows follows_following_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.follows
    ADD CONSTRAINT follows_following_id_fkey FOREIGN KEY (following_id) REFERENCES public.users(user_id);


--
-- Name: frames frames_project_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.frames
    ADD CONSTRAINT frames_project_id_fkey FOREIGN KEY (project_id) REFERENCES public.projects(project_id) ON DELETE CASCADE;


--
-- Name: gallery_comments gallery_comments_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_comments
    ADD CONSTRAINT gallery_comments_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.gallery_comments(comment_id);


--
-- Name: gallery_comments gallery_comments_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_comments
    ADD CONSTRAINT gallery_comments_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: gallery_comments gallery_comments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_comments
    ADD CONSTRAINT gallery_comments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: gallery_images gallery_images_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_images
    ADD CONSTRAINT gallery_images_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: gallery_posts gallery_posts_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_posts
    ADD CONSTRAINT gallery_posts_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.categories(category_id);


--
-- Name: gallery_posts gallery_posts_origin_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_posts
    ADD CONSTRAINT gallery_posts_origin_post_id_fkey FOREIGN KEY (origin_post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: gallery_posts gallery_posts_project_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_posts
    ADD CONSTRAINT gallery_posts_project_id_fkey FOREIGN KEY (project_id) REFERENCES public.projects(project_id);


--
-- Name: gallery_posts gallery_posts_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_posts
    ADD CONSTRAINT gallery_posts_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: gallery_reports gallery_reports_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_reports
    ADD CONSTRAINT gallery_reports_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.users(user_id);


--
-- Name: gallery_reports gallery_reports_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_reports
    ADD CONSTRAINT gallery_reports_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: gallery_reports gallery_reports_reporter_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gallery_reports
    ADD CONSTRAINT gallery_reports_reporter_id_fkey FOREIGN KEY (reporter_id) REFERENCES public.users(user_id);


--
-- Name: layers layers_frame_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.layers
    ADD CONSTRAINT layers_frame_id_fkey FOREIGN KEY (frame_id) REFERENCES public.frames(frame_id) ON DELETE CASCADE;


--
-- Name: likes likes_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.likes
    ADD CONSTRAINT likes_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: notifications notifications_sender_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_sender_id_fkey FOREIGN KEY (sender_id) REFERENCES public.users(user_id);


--
-- Name: notifications notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: palettes palettes_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.palettes
    ADD CONSTRAINT palettes_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: password_reset_tokens password_reset_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: payments payments_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: post_collaborators post_collaborators_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_collaborators
    ADD CONSTRAINT post_collaborators_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: post_collaborators post_collaborators_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_collaborators
    ADD CONSTRAINT post_collaborators_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: post_tags post_tags_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_tags
    ADD CONSTRAINT post_tags_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.gallery_posts(post_id);


--
-- Name: post_tags post_tags_tag_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.post_tags
    ADD CONSTRAINT post_tags_tag_id_fkey FOREIGN KEY (tag_id) REFERENCES public.tags(tag_id);


--
-- Name: profiles profiles_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: project_members project_members_inviter_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.project_members
    ADD CONSTRAINT project_members_inviter_id_fkey FOREIGN KEY (inviter_id) REFERENCES public.users(user_id);


--
-- Name: project_members project_members_project_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.project_members
    ADD CONSTRAINT project_members_project_id_fkey FOREIGN KEY (project_id) REFERENCES public.projects(project_id);


--
-- Name: project_members project_members_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.project_members
    ADD CONSTRAINT project_members_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: projects projects_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.projects
    ADD CONSTRAINT projects_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: refresh_tokens refresh_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: request_post_images request_post_images_request_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.request_post_images
    ADD CONSTRAINT request_post_images_request_post_id_fkey FOREIGN KEY (request_post_id) REFERENCES public.request_posts(request_post_id);


--
-- Name: request_posts request_posts_client_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.request_posts
    ADD CONSTRAINT request_posts_client_id_fkey FOREIGN KEY (client_id) REFERENCES public.users(user_id);


--
-- Name: settlements settlements_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.settlements
    ADD CONSTRAINT settlements_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);


--
-- Name: user_blocks user_blocks_target_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_blocks
    ADD CONSTRAINT user_blocks_target_user_id_fkey FOREIGN KEY (target_user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- Name: user_blocks user_blocks_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_blocks
    ADD CONSTRAINT user_blocks_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict 57uhyG0q2hL1fw9HqOYk3eDLwJoz7dGma8Sc99yTK3XZ5drmmtmFeBJKMCHcf6X

